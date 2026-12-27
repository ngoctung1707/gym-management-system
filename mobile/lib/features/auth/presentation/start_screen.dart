import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/session/session_providers.dart';
import '../../../core/widgets/app_logo.dart';
import '../../../core/widgets/skeleton.dart';
import '../../../core/widgets/state_block.dart';

/// Khôi phục phiên khi mở ứng dụng. Xong thì bộ điều hướng tự chuyển màn.
class StartScreen extends ConsumerStatefulWidget {
  const StartScreen({super.key});

  @override
  ConsumerState<StartScreen> createState() => _StartScreenState();
}

class _StartScreenState extends ConsumerState<StartScreen> {
  Object? _error;
  bool _running = false;

  @override
  void initState() {
    super.initState();
    unawaited(_restore());
  }

  Future<void> _restore() async {
    setState(() => _running = true);
    Object? error;
    try {
      await ref.read(apiClientProvider).restore();
    } on Object catch (e) {
      error = e;
    }
    if (mounted) {
      setState(() {
        _running = false;
        _error = error;
      });
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: Column(
            spacing: 24,
            children: [
              const AppLogo(),
              if (_error case final error?)
                ErrorState(
                  title: 'Chưa kết nối được',
                  error: error,
                  retrying: _running,
                  onRetry: _restore,
                )
              else
                const SkeletonBlock(label: 'Đang mở ứng dụng'),
            ],
          ),
        ),
      ),
    ),
  );
}
