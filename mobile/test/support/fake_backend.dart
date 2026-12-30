import 'dart:async';
import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter/services.dart';
import 'package:gym_mobile/core/api/api.dart';

typedef Call = ({
  String path,
  String? token,
  Map<String, Object?> headers,
  String body,
});
typedef Handler = FutureOr<ResponseBody> Function(Call call);

ResponseBody json(int status, Object? body) => ResponseBody.fromString(
  jsonEncode(body),
  status,
  headers: {
    Headers.contentTypeHeader: [
      status < 400 ? 'application/json' : 'application/problem+json',
    ],
  },
);

ResponseBody problem(int status, String code) => json(status, {
  'type': 'about:blank',
  'title': code,
  'status': status,
  'code': code,
  'traceId': 't1',
});

/// Backend giả: chỉ [valid] là access token còn dùng được, mỗi lần làm mới cấp token kế tiếp.
class FakeBackend implements HttpClientAdapter {
  String valid = 'none';
  final calls = <Call>[];
  final handlers = <String, Handler>{};
  int _issued = 0;

  /// Các yêu cầu tới /auth/** đang được xử lý, để phát hiện chạy chồng nhau.
  int _authRunning = 0;
  bool overlapped = false;

  ResponseBody issue([int userId = 1]) {
    _issued++;
    valid = 'access-$_issued';
    return json(200, {
      'accessToken': valid,
      'accessTokenExpiresAt': '2026-12-27T08:00:00+07:00',
      'refreshToken': 'refresh-$_issued',
      'user': me(userId),
    });
  }

  static Map<String, Object?> me(int userId) => {
    'userId': userId,
    'role': 'MEMBER',
    'permissions': <String>[],
    'fullName': 'Người dùng',
    'mustChangePassword': false,
  };

  int count(String path) => calls.where((call) => call.path == path).length;
  Call last(String path) => calls.lastWhere((call) => call.path == path);

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? stream,
    Future<void>? cancel,
  ) async {
    final bytes =
        await stream?.expand((chunk) => chunk).toList() ?? const <int>[];
    final call = (
      path: options.uri.toString().replaceFirst('http://backend/api', ''),
      token: (options.headers['Authorization'] as String?)?.replaceFirst(
        'Bearer ',
        '',
      ),
      headers: options.headers,
      // Yêu cầu có ảnh không phải là chữ.
      body: utf8.decode(bytes, allowMalformed: true),
    );
    calls.add(call);
    final auth = call.path.startsWith('/auth/');
    if (auth) {
      overlapped |= _authRunning > 0;
      _authRunning++;
    }
    try {
      return await _respond(call);
    } finally {
      if (auth) _authRunning--;
    }
  }

  FutureOr<ResponseBody> _respond(Call call) {
    if (handlers[call.path] case final handler?) return handler(call);
    if (const {
      '/auth/login',
      '/auth/refresh',
      '/auth/register/verify',
    }.contains(call.path)) {
      return issue();
    }
    if (call.token != valid) return problem(401, 'UNAUTHENTICATED');
    switch (call.path) {
      case '/auth/password/change':
        return issue();
      case '/auth/logout':
        valid = 'none';
        return ResponseBody.fromString('', 204);
      case '/me':
        return json(200, me(1));
      case '/me/memberships/current':
        return json(200, <String, Object?>{});
      default:
        return json(200, <Object?>[]);
    }
  }

  @override
  void close({bool force = false}) {}
}

class FakeStore implements RefreshTokenStore {
  String? token;
  bool broken = false;
  bool readBroken = false;

  /// Số lần ghi kế tiếp sẽ lỗi.
  int failingWrites = 0;
  Future<void>? readGate;
  Future<void>? writeGate;
  final operations = <String>[];

  void _run(String operation, {bool fails = false}) {
    operations.add(operation);
    if (broken || fails) throw PlatformException(code: 'hỏng');
  }

  @override
  Future<String?> read() async {
    _run('đọc', fails: readBroken);
    await readGate;
    return token;
  }

  @override
  Future<void> write(String value) async {
    _run('ghi', fails: failingWrites-- > 0);
    await writeGate;
    token = value;
  }

  @override
  Future<void> clear() async {
    _run('xóa');
    token = null;
  }
}
