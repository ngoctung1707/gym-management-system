import 'dart:async';
import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';

const password = 'mat-khau-bi-mat';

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
      body: utf8.decode(bytes),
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
    if (call.path == '/auth/login' || call.path == '/auth/refresh') {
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

/// Đợi mọi việc bất đồng bộ đang có thể chạy tiếp chạy xong.
Future<void> settle() => Future<void>.delayed(const Duration(milliseconds: 10));

void main() {
  late FakeBackend backend;
  late FakeStore store;
  late ApiClient api;

  ApiClient open() =>
      ApiClient(baseUrl: 'http://backend/api/', store: store, adapter: backend);

  setUp(() {
    backend = FakeBackend();
    store = FakeStore();
    api = open();
  });

  Future<Me> login() =>
      api.login(identifier: 'a@example.com', password: password);
  Future<Me> changePassword() => api.changePassword(
    currentPassword: password,
    newPassword: 'moi-hoan-toan',
  );
  Future<Object?> packages() =>
      api.request('GET', '/packages', decode: (body) => body);
  void expire() => backend.valid = 'expired-elsewhere';
  SessionState state() => api.session.state.value;
  Future<ResponseBody> offline(Call _) =>
      throw const FormatException('Mất mạng giả');

  Future<String> codeOf(Future<Object?> future) async {
    try {
      await future;
      return 'OK';
    } on ApiException catch (e) {
      return e.code ?? 'NO_CODE';
    }
  }

  test('hai yêu cầu cùng lúc khi token hết hạn chỉ làm mới một lần', () async {
    await login();
    expire();

    final results = await Future.wait([api.getMe(), packages()]);

    expect((results[0]! as Me).userId, 1);
    expect(results[1], isEmpty);
    expect(backend.count('/auth/refresh'), 1);
    expect(backend.count('/me'), 2);
    expect(backend.count('/packages'), 2);
  });

  test(
    '401 đến muộn, khi đã có token mới: chỉ gửi lại, không làm mới nữa',
    () async {
      await login();
      expire();
      final slow = Completer<void>();
      var first = true;
      backend.handlers['/packages'] = (call) async {
        if (first) {
          first = false;
          await slow.future;
        }
        return call.token == backend.valid
            ? json(200, <Object?>[])
            : problem(401, 'UNAUTHENTICATED');
      };

      final late = packages();
      await api.getMe();
      slow.complete();

      expect(await late, isEmpty);
      expect(backend.count('/auth/refresh'), 1);
    },
  );

  test('token cấp lại trong cùng một giây giống hệt token cũ: vẫn chỉ làm mới một lần', () async {
    await login();
    var rejected = false;
    backend.handlers['/me'] = (_) {
      if (rejected) return json(200, FakeBackend.me(1));
      rejected = true;
      return problem(401, 'UNAUTHENTICATED');
    };
    backend.handlers['/auth/refresh'] = (_) => json(200, {
      'accessToken': backend.valid,
      'accessTokenExpiresAt': '2026-12-27T08:00:00+07:00',
      'refreshToken': 'refresh-moi',
      'user': FakeBackend.me(1),
    });

    expect(await codeOf(api.getMe()), 'OK');
    expect(backend.count('/auth/refresh'), 1);
    expect(store.token, 'refresh-moi');
  });

  test('gửi lại đúng một lần, vẫn 401 thì báo lỗi', () async {
    await login();
    backend.handlers['/me'] = (_) => problem(401, 'UNAUTHENTICATED');

    expect(await codeOf(api.getMe()), 'UNAUTHENTICATED');
    expect(backend.count('/me'), 2);
    expect(backend.count('/auth/refresh'), 1);
  });

  test('sai mật khẩu khi đăng nhập không gây làm mới', () async {
    backend.handlers['/auth/login'] = (_) =>
        problem(401, 'INVALID_CREDENTIALS');
    expect(await codeOf(login()), 'INVALID_CREDENTIALS');
    expect(backend.count('/auth/refresh'), 0);
  });

  test(
    'ghi refresh token mới vào kho xong rồi mới gửi lại các yêu cầu đang chờ',
    () async {
      await login();
      expire();
      final slowWrite = Completer<void>();
      store.writeGate = slowWrite.future;
      // Yêu cầu thứ hai chỉ nhận 401 khi việc ghi kho đã bắt đầu.
      final slow401 = Completer<void>();
      var first = true;
      backend.handlers['/packages'] = (call) async {
        if (first) {
          first = false;
          await slow401.future;
          return problem(401, 'UNAUTHENTICATED');
        }
        return json(200, <Object?>[]);
      };

      final waiting = Future.wait([api.getMe(), packages()]);
      await settle();
      slow401.complete();
      await settle();
      expect(backend.count('/auth/refresh'), 1);
      expect(store.token, 'refresh-1');
      expect([backend.count('/me'), backend.count('/packages')], [1, 1]);

      slowWrite.complete();
      await waiting;
      expect(store.token, 'refresh-2');
      expect([backend.count('/me'), backend.count('/packages')], [2, 2]);
      expect(backend.count('/auth/refresh'), 1);
    },
  );

  test(
    'làm mới bằng nội dung JSON, không kèm cookie, không kèm access token',
    () async {
      await login();
      expire();
      await api.getMe();

      final refresh = backend.last('/auth/refresh');
      expect(jsonDecode(refresh.body), {'refreshToken': 'refresh-1'});
      expect(refresh.token, isNull);
      expect(
        refresh.headers.keys.map((name) => name.toLowerCase()),
        isNot(contains('cookie')),
      );
    },
  );

  test(
    'SESSION_EXPIRED: xóa phiên và kho, sau đó không thử làm mới nữa',
    () async {
      await login();
      expire();
      backend.handlers['/auth/refresh'] = (_) =>
          problem(401, 'SESSION_EXPIRED');

      expect(await Future.wait([codeOf(api.getMe()), codeOf(packages())]), [
        'SESSION_EXPIRED',
        'SESSION_EXPIRED',
      ]);
      expect(state(), isA<SignedOut>());
      expect(store.token, isNull);
      expect(await codeOf(api.getMe()), 'UNAUTHENTICATED');
      expect(backend.count('/auth/refresh'), 1);
    },
  );

  final temporaryFailures = <String, Handler>{
    'mất mạng': offline,
    'lỗi 500': (_) => problem(500, 'INTERNAL_ERROR'),
    '401 không phải JSON': (_) => ResponseBody.fromString('<html>', 401),
    '200 thiếu refreshToken': (_) => json(200, {
      'accessToken': 'x',
      'accessTokenExpiresAt': '2026-12-27T08:00:00+07:00',
      'user': FakeBackend.me(1),
    }),
  };
  temporaryFailures.forEach((name, handler) {
    test('làm mới gặp $name: giữ phiên, lần sau làm mới lại được', () async {
      await login();
      expire();
      backend.handlers['/auth/refresh'] = handler;
      expect(await codeOf(api.getMe()), isNot('OK'));
      expect(state(), isA<SignedIn>());
      expect(store.token, 'refresh-1');

      backend.handlers.remove('/auth/refresh');
      expect(await codeOf(api.getMe()), 'OK');
    });
  });

  test('mở lại ứng dụng: khôi phục phiên từ kho', () async {
    store.token = 'da-luu';
    expect(await api.restore(), isA<SignedIn>());
    expect(jsonDecode(backend.last('/auth/refresh').body), {
      'refreshToken': 'da-luu',
    });
    expect(store.token, 'refresh-1');
  });

  test('kho trống: chưa đăng nhập, không gọi backend', () async {
    expect(await api.restore(), isA<SignedOut>());
    expect(backend.calls, isEmpty);
  });

  test('khôi phục lúc mất mạng: báo lỗi, giữ token, gọi lại được', () async {
    store.token = 'da-luu';
    backend.handlers['/auth/refresh'] = offline;
    expect(await codeOf(api.restore()), 'NO_CODE');
    expect(state(), isA<SessionUnknown>());
    expect(store.token, 'da-luu');

    backend.handlers.remove('/auth/refresh');
    expect(await api.restore(), isA<SignedIn>());
  });

  test(
    'kho hỏng: coi như chưa đăng nhập, vẫn đăng nhập, làm mới, đăng xuất được',
    () async {
      store.broken = true;
      expect(await api.restore(), isA<SignedOut>());

      await login();
      expire();
      expect(await codeOf(api.getMe()), 'OK');
      await api.logout();
      expect(state(), isA<SignedOut>());
    },
  );

  test('đọc kho lỗi: coi như chưa đăng nhập, không xóa kho, lần mở sau vẫn còn phiên', () async {
    store
      ..token = 'da-luu'
      ..readBroken = true;
    expect(await api.restore(), isA<SignedOut>());
    expect(store.operations, ['đọc']);
    expect(backend.calls, isEmpty);

    store.readBroken = false;
    expect(await open().restore(), isA<SignedIn>());
    expect(jsonDecode(backend.last('/auth/refresh').body), {
      'refreshToken': 'da-luu',
    });
  });

  test(
    'đọc kho quá thời gian: coi như chưa đăng nhập, không xóa kho',
    () async {
      store
        ..token = 'da-luu'
        ..readGate = Completer<void>().future;
      final session = Session(
        store: store,
        requestRefresh: (_) => throw UnimplementedError(),
        storeTimeout: const Duration(milliseconds: 20),
      );
      expect(
        await codeOf(session.renew(session.credential)),
        'SESSION_EXPIRED',
      );
      expect(session.state.value, isA<SignedOut>());
      expect(store.operations, ['đọc']);
      expect(store.token, 'da-luu');
    },
  );

  test('đăng nhập lại sau khi đọc kho lỗi: ghi đè token cũ', () async {
    store
      ..token = 'da-luu'
      ..readBroken = true;
    await api.restore();
    await login();
    expect(store.token, 'refresh-1');
    expect(store.operations, ['đọc', 'ghi']);
  });

  test('ghi kho lỗi: xóa khóa rồi ghi lại đúng một lần', () async {
    store
      ..token = 'cu'
      ..failingWrites = 1;
    await login();
    expect(store.operations, ['ghi', 'xóa', 'ghi']);
    expect(store.token, 'refresh-1');

    store
      ..operations.clear()
      ..failingWrites = 2;
    expire();
    expect(await codeOf(api.getMe()), 'OK');
    expect(store.operations, ['ghi', 'xóa', 'ghi']);
    expect(
      store.token,
      isNull,
      reason: 'token cũ đã xoay vòng, không được giữ',
    );
    expect(state(), isA<SignedIn>());
  });

  test('chỉ xóa kho khi đăng xuất hoặc nhận SESSION_EXPIRED', () async {
    await login();
    expire();
    for (final code in ['INTERNAL_ERROR', 'VALIDATION_FAILED']) {
      backend.handlers['/auth/refresh'] = (_) => problem(500, code);
      expect(await codeOf(api.getMe()), code);
    }
    expect(store.operations, isNot(contains('xóa')));

    backend.handlers['/auth/refresh'] = (_) => problem(401, 'SESSION_EXPIRED');
    expect(await codeOf(api.getMe()), 'SESSION_EXPIRED');
    expect(store.operations.where((name) => name == 'xóa'), hasLength(1));

    backend.handlers.clear();
    await login();
    await api.logout();
    expect(store.operations.where((name) => name == 'xóa'), hasLength(2));
    expect(store.token, isNull);
  });

  test('kho treo không làm treo ứng dụng', () async {
    store.writeGate = Completer<void>().future;
    final session = Session(
      store: store,
      requestRefresh: (_) => throw UnimplementedError(),
      storeTimeout: const Duration(milliseconds: 20),
    );
    await session.start(
      AuthSession(
        accessToken: 'a',
        refreshToken: 'r',
        accessTokenExpiresAt: DateTime.utc(2026),
        user: Me.fromJson(FakeBackend.me(1)),
      ),
    );
    expect(session.state.value, isA<SignedIn>());
  });

  final exclusiveCalls = <String, Future<Object?> Function()>{
    '/auth/login': login,
    '/auth/password/change': changePassword,
    '/auth/logout': () => api.logout(),
  };
  exclusiveCalls.forEach((path, call) {
    test('$path đợi lần làm mới đang chạy xong rồi mới gửi', () async {
      await login();
      backend.calls.clear();
      expire();
      final slow = Completer<void>();
      backend.handlers['/auth/refresh'] = (_) async {
        await slow.future;
        return backend.issue();
      };

      final waiting = codeOf(api.getMe());
      await settle();
      final running = call();
      await settle();
      expect(backend.count('/auth/refresh'), 1);
      expect(backend.count(path), 0);

      slow.complete();
      await running;
      await waiting;
      expect(backend.count(path), 1);
      expect(backend.overlapped, isFalse);
    });

    test('trong lúc $path chạy thì không bắt đầu làm mới', () async {
      await login();
      final slow = Completer<void>();
      backend.handlers[path] = (_) async {
        await slow.future;
        return path == '/auth/logout'
            ? ResponseBody.fromString('', 204)
            : backend.issue();
      };

      final running = call();
      await settle();
      expire();
      final other = codeOf(api.getMe());
      await settle();
      expect(backend.count('/me'), 1);
      expect(backend.count('/auth/refresh'), 0);

      slow.complete();
      await running;
      // Đổi mật khẩu: cùng người dùng nên gửi lại bằng token mới. Đăng nhập, đăng xuất: không gửi lại dưới phiên khác.
      expect(
        await other,
        path == '/auth/password/change' ? 'OK' : 'UNAUTHENTICATED',
      );
      expect(backend.count('/auth/refresh'), 0);
      expect(backend.overlapped, isFalse);
    });
  });

  test('đổi mật khẩu khi token đã hết hạn: làm mới trước rồi gửi lại; thay cả hai token', () async {
    await login();
    expire();
    await changePassword();

    expect(backend.calls.map((call) => call.path), [
      '/auth/login',
      '/auth/password/change',
      '/auth/refresh',
      '/auth/password/change',
    ]);
    expect(
      backend.last('/auth/password/change').headers['X-Client-Type'],
      'mobile',
    );
    expect(store.token, 'refresh-3');
    expect(await codeOf(api.getMe()), 'OK');
    expect(backend.last('/me').token, 'access-3');
  });

  test('đổi mật khẩu đang chờ gửi lại thì người khác đăng nhập: không gửi dưới phiên của người đó', () async {
    await login();
    expire();
    final slow = Completer<void>();
    backend.handlers['/auth/refresh'] = (_) async {
      await slow.future;
      return backend.issue();
    };
    backend.handlers['/auth/login'] = (_) => backend.issue(2);

    final change = codeOf(changePassword());
    await settle();
    final other = login();
    slow.complete();
    await other;

    expect(await change, 'UNAUTHENTICATED');
    expect(backend.count('/auth/password/change'), 1);
    expect((state() as SignedIn).user.userId, 2);
  });

  test('đăng xuất: xóa kho; lỗi mạng thì giữ phiên; phiên đã hết hạn cũng coi là xong', () async {
    await login();
    backend.handlers['/auth/logout'] = offline;
    expect(await codeOf(api.logout()), 'NO_CODE');
    expect(state(), isA<SignedIn>());
    expect(store.token, 'refresh-1');

    backend.handlers.remove('/auth/logout');
    await api.logout();
    expect(state(), isA<SignedOut>());
    expect(store.token, isNull);

    await login();
    expire();
    backend.handlers['/auth/refresh'] = (_) => problem(401, 'SESSION_EXPIRED');
    await api.logout();
    expect(state(), isA<SignedOut>());
  });

  test('PASSWORD_CHANGE_REQUIRED: phát sự kiện riêng, không xóa phiên, không làm mới', () async {
    await login();
    backend.handlers['/packages'] = (_) =>
        problem(403, 'PASSWORD_CHANGE_REQUIRED');
    var events = 0;
    final subscription = api.session.passwordChangeRequired.listen(
      (_) => events++,
    );

    expect(await codeOf(packages()), 'PASSWORD_CHANGE_REQUIRED');
    await settle();
    expect(events, 1);
    expect(state(), isA<SignedIn>());
    expect(store.token, 'refresh-1');
    expect(backend.count('/auth/refresh'), 0);
    await subscription.cancel();
  });

  test('gửi lại yêu cầu có tệp đính kèm nguyên vẹn', () async {
    await login();
    expire();
    final form = FormData.fromMap({
      'file': MultipartFile.fromString('noi-dung-anh', filename: 'a.png'),
    });

    await api.request('PUT', '/me/avatar', body: form, decode: (_) => null);

    final uploads = backend.calls
        .where((call) => call.path == '/me/avatar')
        .toList();
    expect(uploads, hasLength(2));
    expect(uploads.every((call) => call.body.contains('noi-dung-anh')), isTrue);
  });

  test('deviceName được cắt còn 120 ký tự, không cắt đôi emoji, bỏ ký tự điều khiển', () async {
    Future<String> sent(String name) async {
      await api.login(identifier: 'a', password: password, deviceName: name);
      final body =
          jsonDecode(backend.last('/auth/login').body) as Map<String, Object?>;
      return body['deviceName']! as String;
    }

    expect(await sent('a' * 200), 'a' * 120);
    expect(await sent('${'a' * 119}😀b'), 'a' * 119);
    expect(await sent('Máy\ncủa tôi'), 'Máy của tôi');
    expect(backend.last('/auth/login').headers['X-Client-Type'], 'mobile');
  });

  test('phản hồi HTML hoặc JSON sai tài liệu thành ApiException, không làm sập ứng dụng', () async {
    await login();
    for (final (status, body) in [
      (400, '<!doctype html>'),
      (200, '<html>'),
      (200, '{"userId": "chu"}'),
      (502, ''),
    ]) {
      backend.handlers['/me'] = (_) => ResponseBody.fromString(body, status);
      expect(await codeOf(api.getMe()), 'NO_CODE', reason: '$status $body');
    }
    expect(state(), isA<SignedIn>());
  });

  test(
    'từ chối đường dẫn đầy đủ để không gửi token sang máy chủ khác',
    () async {
      await login();
      await expectLater(
        api.download('http://may-chu-khac/x'),
        throwsArgumentError,
      );
      expect(backend.calls, hasLength(1));
    },
  );

  test('không ghi token, mật khẩu, Authorization ra log hay vào lỗi', () async {
    final printed = <String>[];
    final errors = <Object>[];
    await runZoned(
      () async {
        await login();
        expire();
        await api.getMe();
        backend.handlers['/me'] = offline;
        backend.handlers['/auth/password/change'] = (_) =>
            problem(422, 'CURRENT_PASSWORD_WRONG');
        for (final call in <Future<Object?> Function()>[
          api.getMe,
          changePassword,
        ]) {
          try {
            await call();
          } on ApiException catch (e) {
            errors.add(e);
          }
        }
        await api.logout();
      },
      zoneSpecification: ZoneSpecification(
        print: (_, _, _, line) => printed.add(line),
      ),
    );

    expect(printed, isEmpty);
    expect(errors, hasLength(2));
    expect(
      errors.join(' '),
      isNot(matches(RegExp('access-|refresh-|mat-khau|moi-hoan-toan|Bearer'))),
    );
  });
}
