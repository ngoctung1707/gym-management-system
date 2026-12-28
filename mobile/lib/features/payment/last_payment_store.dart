import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Mã giao dịch VNPay gần nhất của người đang dùng máy, để Trang chủ còn theo dõi được sau khi ứng dụng bị đóng.
/// Mọi hàm đều có thể ném lỗi: mất mã thì chỉ mất dải trạng thái, gói vẫn được đối soát ở backend.
abstract interface class LastPaymentStore {
  /// `null` khi chưa có, hoặc mã đang giữ là của tài khoản khác.
  Future<String?> read(int userId);

  Future<void> write(int userId, String transactionRef);

  /// Gọi khi đăng xuất và khi giao dịch đã xong.
  Future<void> clear();
}

class SecureLastPaymentStore implements LastPaymentStore {
  const SecureLastPaymentStore([
    this._storage = const FlutterSecureStorage(
      aOptions: AndroidOptions(resetOnError: false),
    ),
  ]);

  static const _key = 'last_payment';

  final FlutterSecureStorage _storage;

  @override
  Future<String?> read(int userId) async {
    final owner = '$userId:';
    final value = await _storage.read(key: _key);
    return value != null && value.startsWith(owner)
        ? value.substring(owner.length)
        : null;
  }

  @override
  Future<void> write(int userId, String transactionRef) =>
      _storage.write(key: _key, value: '$userId:$transactionRef');

  @override
  Future<void> clear() => _storage.delete(key: _key);
}
