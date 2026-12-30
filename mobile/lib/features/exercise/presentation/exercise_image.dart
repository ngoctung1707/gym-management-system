import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';

/// Ảnh minh họa của bài. Chưa có ảnh hoặc không tải được thì hiện [fallback].
class ExerciseImage extends ConsumerWidget {
  const ExerciseImage({
    super.key,
    required this.url,
    required this.fallback,
    this.label,
    this.width,
    this.height,
    this.fit = BoxFit.cover,
  });

  final String? url;
  final Widget fallback;

  /// Câu cho trình đọc màn hình. `null` khi ảnh chỉ để trang trí.
  final String? label;
  final double? width;
  final double? height;
  final BoxFit fit;

  @override
  Widget build(BuildContext context, WidgetRef ref) => switch (url) {
    final url? => ClipRRect(
      borderRadius: const BorderRadius.all(AppRadius.md),
      child: Image.network(
        ref.watch(apiClientProvider).fileUrl(url).toString(),
        width: width,
        height: height,
        fit: fit,
        semanticLabel: label,
        excludeFromSemantics: label == null,
        errorBuilder: (_, _, _) => fallback,
      ),
    ),
    _ => fallback,
  };
}
