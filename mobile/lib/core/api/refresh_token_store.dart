import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Nơi giữ refresh token giữa các lần mở ứng dụng. Mọi hàm đều có thể ném lỗi, [Session] xử lý.
abstract interface class RefreshTokenStore {
  Future<String?> read();

  Future<void> write(String token);

  Future<void> clear();
}

/// Kho bảo mật của hệ điều hành.
class SecureRefreshTokenStore implements RefreshTokenStore {
  const SecureRefreshTokenStore([
    this._storage = const FlutterSecureStorage(aOptions: _keepOnError),
  ]);

  static const _key = 'refresh_token';

  /// Mặc định plugin tự xóa sạch kho khi đọc hoặc ghi lỗi, làm mất cả phiên chỉ lỗi tạm thời.
  static const _keepOnError = AndroidOptions(resetOnError: false);

  /// Khóa mã hóa hỏng hẳn thì lệnh xóa thường cũng lỗi: cho plugin dọn cả kho để lần ghi sau dùng được.
  static const _resetOnError = AndroidOptions(resetOnError: true);

  final FlutterSecureStorage _storage;

  @override
  Future<String?> read() => _storage.read(key: _key);

  @override
  Future<void> write(String token) => _storage.write(key: _key, value: token);

  @override
  Future<void> clear() => _storage.delete(key: _key, aOptions: _resetOnError);
}
