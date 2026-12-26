import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Nơi giữ refresh token giữa các lần mở ứng dụng. Mọi hàm đều có thể ném lỗi, [Session] xử lý.
abstract interface class RefreshTokenStore {
  Future<String?> read();

  Future<void> write(String token);

  Future<void> clear();
}

/// Kho bảo mật của hệ điều hành.
class SecureRefreshTokenStore implements RefreshTokenStore {
  const SecureRefreshTokenStore([this._storage = const FlutterSecureStorage()]);

  static const _key = 'refresh_token';

  final FlutterSecureStorage _storage;

  @override
  Future<String?> read() => _storage.read(key: _key);

  @override
  Future<void> write(String token) => _storage.write(key: _key, value: token);

  @override
  Future<void> clear() => _storage.delete(key: _key);
}
