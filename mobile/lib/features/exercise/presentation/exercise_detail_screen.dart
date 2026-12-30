import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/page_opener.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/async_view.dart';
import '../../../core/widgets/form_error.dart';
import '../exercise_providers.dart';
import '../exercise_text.dart';
import 'exercise_image.dart';

/// Chi tiết một bài của MB-39.
class ExerciseDetailScreen extends ConsumerStatefulWidget {
  const ExerciseDetailScreen({super.key, required this.exerciseId});

  final int exerciseId;

  @override
  ConsumerState<ExerciseDetailScreen> createState() =>
      _ExerciseDetailScreenState();
}

class _ExerciseDetailScreenState extends ConsumerState<ExerciseDetailScreen> {
  bool _videoFailed = false;

  Future<void> _openVideo(String url) async {
    setState(() => _videoFailed = false);
    bool opened;
    try {
      // Tệp tải lên có địa chỉ tính từ máy chủ API, liên kết YouTube đã đủ địa chỉ.
      opened = await ref.read(pageOpenerProvider)(
        ref.read(apiClientProvider).fileUrl(url),
      );
    } on Exception {
      opened = false;
    }
    if (!opened && mounted) {
      setState(() => _videoFailed = true);
    }
  }

  @override
  Widget build(BuildContext context) {
    final provider = exerciseProvider(widget.exerciseId);
    return Scaffold(
      appBar: AppBar(title: const Text('Bài tập')),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
          child: AsyncView(
            value: ref.watch(provider),
            errorTitle: 'Chưa tải được bài này',
            onRetry: () => ref.invalidate(provider),
            builder: _detail,
          ),
        ),
      ),
    );
  }

  Widget _detail(ExerciseDetail detail) {
    final summary = detail.summary;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 16,
      children: [
        Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Semantics(
              header: true,
              child: Text(summary.name, style: AppText.mobileH2),
            ),
            Text(
              summary.nameVi,
              style: AppText.bodyL.copyWith(color: AppColors.textSecondary),
            ),
          ],
        ),
        ExerciseImage(
          url: summary.imageUrl,
          label: 'Ảnh minh họa ${summary.name}',
          fit: BoxFit.contain,
          fallback: const SizedBox.shrink(),
        ),
        if (detail.videoUrl case final url?) ...[
          AppButton(
            label: detail.videoSource == VideoSource.youtube
                ? 'Xem video trên YouTube'
                : 'Xem video trong trình duyệt',
            onPressed: () => _openVideo(url),
          ),
          if (_videoFailed)
            const FormErrorBox('Máy chưa mở được video, bạn thử lại nhé.'),
        ],
        if (detail.contraindications.isNotEmpty)
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
            decoration: const BoxDecoration(
              color: AppColors.statusPendingBg,
              borderRadius: BorderRadius.all(AppRadius.md),
            ),
            child: Text(
              'Không nên tập khi đang đau ${detail.contraindications.map(regionText).join(', ')}.',
              style: AppText.bodyM,
            ),
          ),
        AppCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 12,
            children: [
              for (final (label, value) in exerciseFacts(detail))
                MergeSemantics(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Text(
                        label,
                        style: AppText.bodyM.copyWith(
                          color: AppColors.textSecondary,
                        ),
                      ),
                      Text(value, style: AppText.bodyL),
                    ],
                  ),
                ),
            ],
          ),
        ),
        Semantics(
          header: true,
          child: const Text('Hướng dẫn', style: AppText.mobileH3),
        ),
        Text(detail.instructions, style: AppText.bodyL),
      ],
    );
  }
}
