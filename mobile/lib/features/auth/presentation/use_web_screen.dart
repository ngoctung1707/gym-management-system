import 'package:material_ui/material_ui.dart';

import '../../../core/widgets/state_block.dart';
import 'logout_button.dart';

/// Tài khoản này làm việc trên trang web, ứng dụng chưa có màn dành cho họ.
class UseWebScreen extends StatelessWidget {
  const UseWebScreen({super.key, required this.description});

  final String description;

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: EmptyState(
            icon: Icons.computer_outlined,
            title: 'Mời bạn dùng trang web',
            description: description,
            action: const LogoutButton(),
          ),
        ),
      ),
    ),
  );
}
