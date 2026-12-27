import 'package:material_ui/material_ui.dart';

import '../../../core/widgets/state_block.dart';

/// Tab chưa có nội dung, được thay khi làm màn của tab đó ở đợt 1.
class ComingSoonTab extends StatelessWidget {
  const ComingSoonTab({
    super.key,
    required this.title,
    required this.description,
  });

  final String title;
  final String description;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: Text(title)),
    body: ListView(
      padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
      children: [
        EmptyState(title: 'Chưa có dữ liệu', description: description),
      ],
    ),
  );
}
