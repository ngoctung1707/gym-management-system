import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/widgets/state_block.dart';
import '../../membership/membership_providers.dart';
import '../../membership/presentation/membership_card.dart';
import '../../payment/payment_providers.dart';
import '../../payment/presentation/payment_banner.dart';

/// MB-05. Mới có phần gói tập; buổi tập trong ngày làm ở T1-11.
class HomeScreen extends ConsumerStatefulWidget {
  const HomeScreen({super.key});

  @override
  ConsumerState<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends ConsumerState<HomeScreen> {
  // Để ứng dụng qua đêm rồi mở lại thì số ngày còn lại đã cũ.
  late final _lifecycle = AppLifecycleListener(
    onResume: () => ref
      ..invalidate(currentMembershipProvider)
      ..invalidate(unfinishedPaymentProvider),
  );

  @override
  void initState() {
    super.initState();
    _lifecycle;
  }

  @override
  void dispose() {
    _lifecycle.dispose();
    super.dispose();
  }

  Future<void> _refresh() async {
    try {
      ref
        ..invalidate(currentMembershipProvider)
        ..invalidate(unfinishedPaymentProvider);
      await ref.read(currentMembershipProvider.future);
    } on Object {
      // Màn đã hiện lỗi hoặc giữ dữ liệu cũ.
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Hôm nay')),
    body: RefreshIndicator(
      onRefresh: _refresh,
      child: ListView(
        physics: const AlwaysScrollableScrollPhysics(),
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        children: const [
          PaymentBanner(),
          MembershipSection(),
          SizedBox(height: 16),
          EmptyState(
            title: 'Chưa có buổi tập',
            description: 'Buổi tập trong ngày của bạn sẽ hiện ở đây.',
          ),
        ],
      ),
    ),
  );
}
