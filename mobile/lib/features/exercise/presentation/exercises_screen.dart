import 'dart:async';

import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_card.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/skeleton.dart';
import '../../../core/widgets/state_block.dart';
import '../exercise_providers.dart';
import '../exercise_text.dart';
import 'exercise_image.dart';

/// MB-39. Lọc theo từng nhóm cơ như API, không chia "Thân trên, Thân dưới" như Figma.
class ExercisesScreen extends ConsumerStatefulWidget {
  const ExercisesScreen({super.key});

  @override
  ConsumerState<ExercisesScreen> createState() => _ExercisesScreenState();
}

class _ExercisesScreenState extends ConsumerState<ExercisesScreen> {
  final _search = TextEditingController();
  Timer? _typing;
  ExerciseFilter _filter = (
    q: null,
    muscleGroup: null,
    equipmentId: null,
    difficulty: null,
  );

  @override
  void initState() {
    super.initState();
    _search.addListener(_onTyping);
  }

  @override
  void dispose() {
    _typing?.cancel();
    _search.dispose();
    super.dispose();
  }

  /// Đợi ngừng gõ rồi mới tìm.
  void _onTyping() {
    _typing?.cancel();
    _typing = Timer(const Duration(milliseconds: 300), _applySearch);
  }

  void _applySearch() {
    final text = _search.text.trim();
    _set(q: () => text.isEmpty ? null : text);
  }

  void _set({
    String? Function()? q,
    String? Function()? muscleGroup,
    int? Function()? equipmentId,
    Level? Function()? difficulty,
  }) {
    final next = (
      q: q == null ? _filter.q : q(),
      muscleGroup: muscleGroup == null ? _filter.muscleGroup : muscleGroup(),
      equipmentId: equipmentId == null ? _filter.equipmentId : equipmentId(),
      difficulty: difficulty == null ? _filter.difficulty : difficulty(),
    );
    if (next != _filter) {
      setState(() => _filter = next);
    }
  }

  void _clear() {
    _search.clear();
    _typing?.cancel();
    _set(
      q: () => null,
      muscleGroup: () => null,
      equipmentId: () => null,
      difficulty: () => null,
    );
  }

  @override
  Widget build(BuildContext context) {
    final provider = exerciseResultsProvider(_filter);
    final results = ref.watch(provider);
    return Scaffold(
      appBar: AppBar(title: const Text('Thư viện bài tập')),
      body: SafeArea(
        child: CustomScrollView(
          keyboardDismissBehavior: ScrollViewKeyboardDismissBehavior.onDrag,
          slivers: [
            SliverPadding(
              padding: const EdgeInsets.fromLTRB(20, 8, 20, 16),
              sliver: SliverToBoxAdapter(child: _filters()),
            ),
            SliverPadding(
              padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
              sliver: switch (results) {
                AsyncValue(value: final found?) => _list(found),
                AsyncValue(error: final error?) => SliverToBoxAdapter(
                  child: ErrorState(
                    title: 'Chưa tải được bài tập',
                    error: error,
                    retrying: results.isLoading,
                    onRetry: () => ref.invalidate(provider),
                  ),
                ),
                _ => const SliverToBoxAdapter(
                  child: SkeletonBlock(label: 'Đang tải bài tập'),
                ),
              },
            ),
          ],
        ),
      ),
    );
  }

  Widget _filters() {
    final muscles = ref.watch(muscleGroupsProvider);
    final equipment = ref.watch(equipmentProvider);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      spacing: 12,
      children: [
        AppTextField(
          label: 'Tìm bài tập',
          helper: 'Tên tiếng Anh hoặc tiếng Việt, không cần gõ dấu',
          controller: _search,
          textInputAction: TextInputAction.search,
          inputFormatters: [LengthLimitingTextInputFormatter(160)],
          onSubmitted: () {
            _typing?.cancel();
            _applySearch();
          },
        ),
        Wrap(
          spacing: 8,
          runSpacing: 4,
          children: [
            _FilterChip<String>(
              title: 'Nhóm cơ',
              value: _filter.muscleGroup,
              options: _options(muscles, (item) => (item.code, item.name)),
              onOpen: () => _reloadIfFailed(
                muscles,
                () => ref.invalidate(muscleGroupsProvider),
              ),
              onChanged: (code) => _set(muscleGroup: () => code),
            ),
            _FilterChip<int>(
              title: 'Thiết bị',
              value: _filter.equipmentId,
              options: _options(equipment, (item) => (item.id, item.name)),
              onOpen: () => _reloadIfFailed(
                equipment,
                () => ref.invalidate(equipmentProvider),
              ),
              onChanged: (id) => _set(equipmentId: () => id),
            ),
            _FilterChip<Level>(
              title: 'Độ khó',
              value: _filter.difficulty,
              options: [
                for (final level in Level.values) (level, levelText(level)),
              ],
              onOpen: () {},
              onChanged: (level) => _set(difficulty: () => level),
            ),
          ],
        ),
      ],
    );
  }

  static List<(T, String)>? _options<T, Item>(
    AsyncValue<List<Item>> items,
    (T, String) Function(Item item) option,
  ) => items.value?.map(option).toList();

  /// Danh mục lỗi thì chỉ nút lọc đó chưa dùng được, bấm vào là tải lại.
  static void _reloadIfFailed(AsyncValue<Object> value, VoidCallback reload) {
    if (value.hasError && !value.isLoading) {
      reload();
    }
  }

  Widget _list(ExerciseResults found) {
    if (found.items.isEmpty) {
      return SliverToBoxAdapter(
        child: EmptyState(
          icon: Icons.search_off,
          title: 'Không tìm thấy bài tập',
          description: 'Bạn thử tên khác hoặc bỏ bớt bộ lọc.',
          action: AppButton(
            label: 'Xóa bộ lọc',
            style: AppButtonStyle.secondary,
            onPressed: _clear,
          ),
        ),
      );
    }
    final hasMore = found.nextPage != null;
    return SliverList.separated(
      itemCount: found.items.length + 1 + (hasMore ? 1 : 0),
      separatorBuilder: (_, _) => const SizedBox(height: 12),
      itemBuilder: (_, index) {
        if (index == 0) {
          return Semantics(
            liveRegion: true,
            child: Text(
              '${found.total} bài tập',
              style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
            ),
          );
        }
        if (index <= found.items.length) {
          return _ExerciseCard(found.items[index - 1]);
        }
        return _LoadMore(
          key: ValueKey(found.nextPage),
          error: found.moreError,
          load: ref.read(exerciseResultsProvider(_filter).notifier).loadMore,
        );
      },
    );
  }
}

/// Nút lọc, bấm thì mở danh sách lựa chọn.
class _FilterChip<T extends Object> extends StatelessWidget {
  const _FilterChip({
    required this.title,
    required this.value,
    required this.options,
    required this.onOpen,
    required this.onChanged,
  });

  final String title;
  final T? value;

  /// `null` khi chưa tải được.
  final List<(T, String)>? options;
  final VoidCallback onOpen;
  final ValueChanged<T?> onChanged;

  @override
  Widget build(BuildContext context) {
    final selected = value != null;
    final name = options
        ?.where((option) => option.$1 == value)
        .map((option) => option.$2)
        .firstOrNull;
    return Semantics(
      button: true,
      child: ActionChip(
        label: Text(selected ? '$title: ${name ?? ''}' : title),
        avatar: const Icon(Icons.expand_more, size: 18),
        labelStyle: AppText.bodyMStrong.copyWith(
          color: selected ? AppColors.textBrand : AppColors.textPrimary,
        ),
        backgroundColor: selected ? AppColors.brandSubtle : AppColors.bgSurface,
        side: BorderSide(
          color: selected ? AppColors.brandIndicator : AppColors.borderStrong,
        ),
        shape: const StadiumBorder(),
        onPressed: () => _open(context),
      ),
    );
  }

  Future<void> _open(BuildContext context) async {
    onOpen();
    final options = this.options;
    if (options == null) {
      showToast(
        ScaffoldMessenger.of(context),
        ToastKind.info,
        'Danh sách này đang tải, bạn bấm lại sau giây lát.',
      );
      return;
    }
    final picked = await showModalBottomSheet<(T?,)>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      showDragHandle: true,
      builder: (context) => ListView(
        shrinkWrap: true,
        padding: const EdgeInsets.fromLTRB(8, 0, 8, 24),
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 8),
            child: Semantics(
              header: true,
              child: Text(title, style: AppText.mobileH3),
            ),
          ),
          for (final (option, name) in [(null, 'Tất cả'), ...options])
            ListTile(
              title: Text(name, style: AppText.bodyL),
              selected: option == value,
              trailing: option == value
                  ? const Icon(Icons.check, color: AppColors.iconBrand)
                  : null,
              onTap: () => Navigator.pop(context, (option,)),
            ),
        ],
      ),
    );
    if (picked case (final option,)) {
      onChanged(option);
    }
  }
}

class _ExerciseCard extends StatelessWidget {
  const _ExerciseCard(this.item);

  final ExerciseSummary item;

  @override
  Widget build(BuildContext context) => AppCard(
    padding: EdgeInsets.zero,
    child: Material(
      type: MaterialType.transparency,
      child: InkWell(
        onTap: () => context.push(Routes.memberExercise(item.id)),
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Row(
            spacing: 12,
            children: [
              ExerciseImage(
                url: item.imageUrl,
                width: 56,
                height: 56,
                fallback: Container(
                  width: 56,
                  height: 56,
                  decoration: const BoxDecoration(
                    color: AppColors.brandSubtle,
                    borderRadius: BorderRadius.all(AppRadius.md),
                  ),
                  child: const Icon(
                    Icons.fitness_center,
                    color: AppColors.iconBrand,
                  ),
                ),
              ),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(item.name, style: AppText.bodyLStrong),
                    Text(item.nameVi, style: AppText.bodyM),
                    Text(
                      [
                        namesOf(item.primaryMuscles),
                        levelText(item.difficulty),
                        if (item.hasVideo) 'Có video',
                      ].join(' · '),
                      style: AppText.bodyM.copyWith(
                        color: AppColors.textSecondary,
                      ),
                    ),
                  ],
                ),
              ),
              const Icon(Icons.chevron_right),
            ],
          ),
        ),
      ),
    ),
  );
}

/// Dòng cuối danh sách: vừa hiện ra là tải trang sau, lỗi thì đợi bấm thử lại.
class _LoadMore extends StatefulWidget {
  const _LoadMore({super.key, required this.error, required this.load});

  final Object? error;
  final Future<void> Function() load;

  @override
  State<_LoadMore> createState() => _LoadMoreState();
}

class _LoadMoreState extends State<_LoadMore> {
  bool _loading = false;

  @override
  void initState() {
    super.initState();
    if (widget.error == null) {
      WidgetsBinding.instance.addPostFrameCallback((_) => unawaited(_load()));
    }
  }

  Future<void> _load() async {
    if (!mounted) {
      return;
    }
    setState(() => _loading = true);
    await widget.load();
    if (mounted) {
      setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) => switch (widget.error) {
    final error? => ErrorState(
      title: 'Chưa tải thêm được',
      error: error,
      retrying: _loading,
      onRetry: _load,
    ),
    _ => const SkeletonBlock(label: 'Đang tải thêm bài tập'),
  };
}
