import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/features/payment/last_payment_store.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('mã gắn với tài khoản, xóa được', () async {
    const channel = MethodChannel(
      'plugins.it_nomads.com/flutter_secure_storage',
    );
    final saved = <String, String>{};
    final messenger =
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    messenger.setMockMethodCallHandler(channel, (call) async {
      final arguments = call.arguments as Map<Object?, Object?>;
      final key = arguments['key']! as String;
      switch (call.method) {
        case 'read':
          return saved[key];
        case 'write':
          saved[key] = arguments['value']! as String;
        case 'delete':
          saved.remove(key);
      }
      return null;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));

    const store = SecureLastPaymentStore();
    expect(await store.read(1), isNull);
    await store.write(1, 'GD-1');
    expect(await store.read(1), 'GD-1');
    expect(await store.read(11), isNull);
    expect(await store.read(2), isNull);
    expect(saved.keys, isNot(contains('refresh_token')));
    await store.clear();
    expect(await store.read(1), isNull);
  });
}
