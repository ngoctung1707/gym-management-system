import 'dart:async';

import 'package:flutter/foundation.dart';

import 'api_exception.dart';
import 'generated/exports.dart';
import 'refresh_token_store.dart';

sealed class SessionState {
  const SessionState();
}

/// Vừa mở ứng dụng, chưa hỏi backend xem phiên đã lưu còn dùng được không.
final class SessionUnknown extends SessionState {
  const SessionUnknown();
}

final class SignedOut extends SessionState {
  const SignedOut();
}

final class SignedIn extends SessionState {
  const SignedIn(this.user);

  final Me user;
}

/// Thông tin đăng nhập mà một yêu cầu đã dùng, để biết 401 của nó còn nói về phiên hiện tại không.
///
/// `version` tăng mỗi khi token đổi hoặc mất. `generation` tăng khi phiên chuyển sang lần đăng nhập khác: yêu cầu cũ
/// không được gửi lại dưới phiên mới.
typedef Credential = ({String? accessToken, int version, int generation});

/// Phiên đăng nhập của ứng dụng. Access token chỉ nằm trong bộ nhớ, refresh token nằm thêm trong [RefreshTokenStore].
class Session {
  Session({
    required this._store,
    required this._requestRefresh,
    this.storeTimeout = const Duration(seconds: 10),
  });

  final RefreshTokenStore _store;
  final Future<AuthSession> Function(String refreshToken) _requestRefresh;

  /// Kho bảo mật treo thì không được treo theo cả ứng dụng.
  final Duration storeTimeout;

  final _state = ValueNotifier<SessionState>(const SessionUnknown());
  final _passwordChangeRequired = StreamController<void>.broadcast();
  String? _accessToken;
  String? _refreshToken;
  int _version = 0;
  int _generation = 0;
  Future<void> _queue = Future.value();
  Future<void>? _refreshing;

  /// Dùng được trực tiếp làm `refreshListenable` của bộ điều hướng.
  ValueListenable<SessionState> get state => _state;

  /// Backend từ chối vì đang dùng mật khẩu tạm. Có thể báo nhiều lần liền nhau, phiên vẫn còn.
  Stream<void> get passwordChangeRequired => _passwordChangeRequired.stream;

  void notifyPasswordChangeRequired() => _passwordChangeRequired.add(null);

  Credential get credential =>
      (accessToken: _accessToken, version: _version, generation: _generation);

  /// Các việc thay phiên (đăng nhập, đổi mật khẩu, đăng xuất, làm mới) chạy lần lượt, không bao giờ chồng nhau.
  Future<T> runExclusive<T>(Future<T> Function() task) {
    final result = _queue.then((_) => task());
    _queue = result.then<void>((_) {}, onError: (Object _) {});
    return result;
  }

  /// Đợi tới khi có token khác token đã bị từ chối. Nhiều yêu cầu cùng gọi thì chung một lần làm mới.
  Future<void> renew(Credential rejected) async {
    while (_version == rejected.version) {
      await (_refreshing ??= runExclusive(() => _refresh(rejected))
          .whenComplete(() => _refreshing = null));
    }
  }

  Future<void> _refresh(Credential rejected) async {
    // Trong lúc chờ tới lượt, đăng nhập hoặc đổi mật khẩu có thể đã thay phiên.
    if (_version != rejected.version) {
      return;
    }
    final token = _refreshToken ?? await _readStored();
    if (token == null) {
      // Không xóa kho: có thể chỉ là đọc lỗi, lần mở sau đọc lại được.
      _signOut();
      throw const ApiException.sessionExpired();
    }
    final AuthSession next;
    try {
      next = await _requestRefresh(token);
    } on ApiException catch (e) {
      if (e.code == ApiException.sessionExpiredCode) {
        await end();
      }
      rethrow;
    }
    await replace(next);
  }

  /// Phiên của một lần đăng nhập mới.
  Future<void> start(AuthSession session) => _set(session, newLogin: true);

  /// Token mới cho đúng người đang đăng nhập.
  Future<void> replace(AuthSession session) => _set(session, newLogin: false);

  /// Backend đã đóng phiên: đăng xuất hoặc `SESSION_EXPIRED`.
  Future<void> end() async {
    _signOut();
    // Xóa không được cũng không sao: backend đã thu hồi token đó.
    await _tryStore(_store.clear);
  }

  void _signOut() {
    _accessToken = null;
    _refreshToken = null;
    _version++;
    _generation++;
    _state.value = const SignedOut();
  }

  /// Lưu xong mới đổi phiên trong bộ nhớ, nên không yêu cầu nào kịp dùng token mới khi token đó chưa nằm trong kho.
  Future<void> _set(AuthSession session, {required bool newLogin}) async {
    final refreshToken = session.refreshToken!;
    Future<void> write() => _store.write(refreshToken);
    if (!await _tryStore(write)) {
      // Xóa trước khi ghi lại: token cũ đã bị xoay vòng, lần mở sau mà dùng lại thì backend coi là bị lấy trộm.
      await _tryStore(_store.clear);
      await _tryStore(write);
    }
    _accessToken = session.accessToken;
    _refreshToken = refreshToken;
    _version++;
    if (newLogin) {
      _generation++;
    }
    _state.value = SignedIn(session.user);
  }

  Future<String?> _readStored() async {
    String? token;
    await _tryStore(() async => token = await _store.read());
    return token;
  }

  /// Kho bảo mật hỏng thì ứng dụng vẫn chạy, chỉ là lần mở sau phải đăng nhập lại.
  Future<bool> _tryStore(Future<void> Function() action) async {
    try {
      await action().timeout(storeTimeout);
      return true;
    } on Object {
      return false;
    }
  }
}
