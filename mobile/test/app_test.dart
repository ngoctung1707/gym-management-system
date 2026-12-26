import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/main.dart';

void main() {
  testWidgets('ứng dụng mở được và hiện tên hệ thống', (tester) async {
    await tester.pumpWidget(const GymApp());

    expect(find.text('Hệ thống quản lý phòng gym'), findsOneWidget);
  });
}
