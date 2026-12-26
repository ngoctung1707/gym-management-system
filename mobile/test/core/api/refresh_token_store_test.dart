import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('plugin không được tự xóa kho khi đọc, ghi lỗi; chỉ lệnh xóa mới được dọn cả kho hỏng', () async {
    const channel = MethodChannel(
      'plugins.it_nomads.com/flutter_secure_storage',
    );
    final resetOnError = <String, Object?>{};
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    messenger.setMockMethodCallHandler(channel, (call) async {
      final arguments = call.arguments as Map<Object?, Object?>;
      final options = arguments['options']! as Map<Object?, Object?>;
      expect(arguments['key'], 'refresh_token');
      resetOnError[call.method] = options['resetOnError'];
      return null;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));

    const store = SecureRefreshTokenStore();
    await store.read();
    await store.write('token');
    await store.clear();

    expect(resetOnError, {'read': 'false', 'write': 'false', 'delete': 'true'});
  });
}
