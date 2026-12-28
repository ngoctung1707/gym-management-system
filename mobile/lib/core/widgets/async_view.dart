import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'skeleton.dart';
import 'state_block.dart';

/// Đang tải, lỗi, hoặc dữ liệu. Tải lại mà lỗi thì vẫn giữ dữ liệu đang có.
class AsyncView<T extends Object> extends StatelessWidget {
  const AsyncView({
    super.key,
    required this.value,
    required this.onRetry,
    required this.builder,
    this.errorTitle = 'Chưa tải được dữ liệu',
  });

  final AsyncValue<T> value;
  final VoidCallback onRetry;
  final Widget Function(T data) builder;
  final String errorTitle;

  @override
  Widget build(BuildContext context) => switch (value) {
    AsyncValue(value: final data?) => builder(data),
    AsyncValue(error: final error?) => ErrorState(
      title: errorTitle,
      error: error,
      retrying: value.isLoading,
      onRetry: onRetry,
    ),
    _ => const SkeletonBlock(),
  };
}
