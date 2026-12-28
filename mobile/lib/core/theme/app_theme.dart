import 'package:material_ui/material_ui.dart';

import 'app_tokens.dart';

/// Giao diện sáng, chỉ dùng tên trong `app_tokens.dart`.
final ThemeData appTheme = _build();

const _controlShape = RoundedRectangleBorder(
  borderRadius: BorderRadius.all(AppRadius.md),
);
const _controlPadding = EdgeInsets.symmetric(horizontal: 20, vertical: 12);
const _controlSize = Size(minTouchSize, minTouchSize);

ThemeData _build() {
  const scheme = ColorScheme.light(
    primary: AppColors.brandPrimary,
    onPrimary: AppColors.textOnBrand,
    primaryContainer: AppColors.brandSubtle,
    onPrimaryContainer: AppColors.textPrimary,
    secondary: AppColors.bgStructure,
    onSecondary: AppColors.textInverse,
    error: AppColors.dangerSolid,
    onError: AppColors.textOnDanger,
    surface: AppColors.bgSurface,
    onSurface: AppColors.textPrimary,
    onSurfaceVariant: AppColors.textSecondary,
    outline: AppColors.borderStrong,
    outlineVariant: AppColors.borderDefault,
  );
  OutlineInputBorder border(Color color, [double width = 1]) =>
      OutlineInputBorder(
        borderRadius: const BorderRadius.all(AppRadius.md),
        borderSide: BorderSide(color: color, width: width),
      );
  return ThemeData(
    colorScheme: scheme,
    scaffoldBackgroundColor: AppColors.bgCanvas,
    materialTapTargetSize: MaterialTapTargetSize.padded,
    textTheme: const TextTheme(
      displaySmall: AppText.metricL,
      headlineMedium: AppText.mobileH1,
      titleLarge: AppText.mobileH2,
      titleMedium: AppText.mobileH3,
      titleSmall: AppText.bodyMStrong,
      bodyLarge: AppText.bodyL,
      bodyMedium: AppText.bodyM,
      bodySmall: AppText.caption,
      labelLarge: AppText.labelButton,
      labelMedium: AppText.labelBadge,
      labelSmall: AppText.labelNav,
    ),
    iconTheme: const IconThemeData(color: AppColors.iconDefault, size: 24),
    appBarTheme: const AppBarTheme(
      backgroundColor: AppColors.bgCanvas,
      foregroundColor: AppColors.textPrimary,
      surfaceTintColor: Colors.transparent,
      elevation: 0,
      scrolledUnderElevation: 0,
      titleTextStyle: AppText.mobileH1,
      iconTheme: IconThemeData(color: AppColors.iconDefault, size: 24),
      toolbarHeight: 64,
      titleSpacing: 20,
      centerTitle: false,
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: ButtonStyle(
        minimumSize: const WidgetStatePropertyAll(_controlSize),
        padding: const WidgetStatePropertyAll(_controlPadding),
        shape: const WidgetStatePropertyAll(_controlShape),
        textStyle: const WidgetStatePropertyAll(AppText.labelButton),
        overlayColor: const WidgetStatePropertyAll(Colors.transparent),
        backgroundColor: WidgetStateProperty.fromMap({
          WidgetState.disabled: AppColors.bgDisabled,
          WidgetState.pressed: AppColors.brandPrimaryPressed,
          WidgetState.any: AppColors.brandPrimary,
        }),
        foregroundColor: WidgetStateProperty.fromMap({
          WidgetState.disabled: AppColors.textDisabled,
          WidgetState.any: AppColors.textOnBrand,
        }),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: ButtonStyle(
        minimumSize: const WidgetStatePropertyAll(_controlSize),
        padding: const WidgetStatePropertyAll(_controlPadding),
        shape: const WidgetStatePropertyAll(_controlShape),
        textStyle: const WidgetStatePropertyAll(AppText.labelButton),
        overlayColor: const WidgetStatePropertyAll(Colors.transparent),
        side: const WidgetStatePropertyAll(
          BorderSide(color: AppColors.borderStrong),
        ),
        backgroundColor: WidgetStateProperty.fromMap({
          WidgetState.disabled: AppColors.bgDisabled,
          WidgetState.pressed: AppColors.bgSurfaceMuted,
          WidgetState.any: AppColors.bgSurface,
        }),
        foregroundColor: WidgetStateProperty.fromMap({
          WidgetState.disabled: AppColors.textDisabled,
          WidgetState.any: AppColors.textPrimary,
        }),
      ),
    ),
    textButtonTheme: TextButtonThemeData(
      style: ButtonStyle(
        minimumSize: const WidgetStatePropertyAll(_controlSize),
        padding: const WidgetStatePropertyAll(_controlPadding),
        shape: const WidgetStatePropertyAll(_controlShape),
        textStyle: const WidgetStatePropertyAll(AppText.labelButton),
        overlayColor: const WidgetStatePropertyAll(Colors.transparent),
        backgroundColor: WidgetStateProperty.fromMap({
          WidgetState.pressed: AppColors.brandSubtle,
          WidgetState.any: Colors.transparent,
        }),
        foregroundColor: WidgetStateProperty.fromMap({
          WidgetState.disabled: AppColors.textDisabled,
          WidgetState.any: AppColors.textBrand,
        }),
      ),
    ),
    inputDecorationTheme: InputDecorationThemeData(
      filled: true,
      fillColor: AppColors.bgSurface,
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      constraints: const BoxConstraints(minHeight: minTouchSize),
      hintStyle: AppText.bodyL.copyWith(color: AppColors.textTertiary),
      helperStyle: AppText.caption.copyWith(color: AppColors.textTertiary),
      errorStyle: AppText.caption.copyWith(color: AppColors.statusExpiredFg),
      helperMaxLines: 3,
      errorMaxLines: 3,
      enabledBorder: border(AppColors.borderInput),
      disabledBorder: border(AppColors.borderDefault),
      focusedBorder: border(AppColors.borderFocus, 2),
      errorBorder: border(AppColors.borderError),
      focusedErrorBorder: border(AppColors.borderError, 2),
    ),
    dividerTheme: const DividerThemeData(
      color: AppColors.borderDefault,
      thickness: 1,
      space: 1,
    ),
    // Viền lúc chưa chọn và màu lúc đã chọn đều đạt 3:1 trên nền trang (06 mục 3).
    checkboxTheme: CheckboxThemeData(
      side: const BorderSide(color: AppColors.borderInput, width: 2),
      fillColor: WidgetStateProperty.fromMap({
        WidgetState.selected: AppColors.brandIndicator,
        WidgetState.any: Colors.transparent,
      }),
      checkColor: const WidgetStatePropertyAll(AppColors.textOnBrand),
    ),
    radioTheme: RadioThemeData(
      fillColor: WidgetStateProperty.fromMap({
        WidgetState.selected: AppColors.brandIndicator,
        WidgetState.any: AppColors.borderInput,
      }),
    ),
    datePickerTheme: DatePickerThemeData(
      backgroundColor: AppColors.bgSurface,
      surfaceTintColor: Colors.transparent,
      todayForegroundColor: WidgetStateProperty.fromMap({
        WidgetState.selected: AppColors.textOnBrand,
        WidgetState.any: AppColors.textBrand,
      }),
      todayBorder: const BorderSide(color: AppColors.brandIndicator),
    ),
    progressIndicatorTheme: const ProgressIndicatorThemeData(
      color: AppColors.brandIndicator,
    ),
    textSelectionTheme: TextSelectionThemeData(
      cursorColor: AppColors.textPrimary,
      selectionHandleColor: AppColors.brandIndicator,
      selectionColor: AppColors.brandPrimary.withValues(alpha: 0.3),
    ),
  );
}
