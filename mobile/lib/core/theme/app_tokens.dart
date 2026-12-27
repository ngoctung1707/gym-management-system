/// Màu, chữ, khoảng cách, bo góc, đổ bóng theo `docs/figma/gym-design-system.js`. Đây là nơi duy nhất được ghi giá trị
/// gốc, thành phần chỉ dùng tên. `test/core/theme/app_tokens_test.dart` đối chiếu với tệp Figma.
/// Màu ghi "khác Figma" là để đạt WCAG 2.1 AA, xem `docs/06-anh-xa-giao-dien.md` mục 3.
library;

import 'package:material_ui/material_ui.dart';

/// Bảng màu gốc, không dùng trực tiếp.
abstract final class _Primitives {
  static const orange50 = Color(0xFFFFF4ED);
  static const orange400 = Color(0xFFFF8547);
  static const orange500 = Color(0xFFFF6B2C);
  static const orange600 = Color(0xFFEA580C);
  static const orange700 = Color(0xFFC2410C);
  static const ink0 = Color(0xFFFFFFFF);
  static const ink50 = Color(0xFFF8FAFC);
  static const ink100 = Color(0xFFF1F4F8);
  static const ink200 = Color(0xFFE3E8EF);
  static const ink300 = Color(0xFFCDD5DF);
  static const ink400 = Color(0xFF9AA4B2);
  static const ink600 = Color(0xFF4B5565);
  static const ink700 = Color(0xFF364152);
  static const ink950 = Color(0xFF0B1220);
  static const green100 = Color(0xFFDCFCE7);
  static const green700 = Color(0xFF15803D);
  static const blue100 = Color(0xFFDBEAFE);
  static const blue500 = Color(0xFF3B82F6);
  static const blue700 = Color(0xFF1D4ED8);
  static const amber100 = Color(0xFFFEF3C7);
  static const amber700 = Color(0xFFB45309);
  static const red100 = Color(0xFFFEE2E2);
  static const red700 = Color(0xFFB91C1C);
  static const violet100 = Color(0xFFEDE9FE);
  static const violet700 = Color(0xFF6D28D9);
}

/// Tên theo biến Figma: `text/primary` là [textPrimary]. Màu `kiosk/*` chỉ có ở web.
abstract final class AppColors {
  static const bgCanvas = _Primitives.ink50;
  static const bgSurface = _Primitives.ink0;
  static const bgSurfaceMuted = _Primitives.ink100;
  static const bgStructure = _Primitives.ink950;
  static const bgDisabled = _Primitives.ink100;
  static const textPrimary = _Primitives.ink950;
  static const textSecondary = _Primitives.ink600;
  static const textTertiary = Color(0xFF657081); // khác Figma
  static const textOnBrand = _Primitives.ink950;
  static const textInverse = _Primitives.ink0;
  static const textBrand = _Primitives.orange700;
  static const textDisabled = _Primitives.ink400;
  static const textOnDanger = _Primitives.ink0;
  static const borderDefault = _Primitives.ink200;
  static const borderStrong = _Primitives.ink300;
  static const borderFocus = _Primitives.blue500;
  static const borderError = _Primitives.red700;
  static const borderInput = Color(0xFF89929F); // khác Figma
  static const brandPrimary = _Primitives.orange500;
  static const brandPrimaryHover = _Primitives.orange400;
  static const brandPrimaryPressed = _Primitives.orange600;
  static const brandSubtle = _Primitives.orange50;
  static const brandIndicator = _Primitives.orange600; // khác Figma
  static const iconDefault = _Primitives.ink700;
  static const iconMuted = _Primitives.ink400;
  static const iconBrand = _Primitives.orange600;
  static const iconInverse = _Primitives.ink0;
  static const dangerSolid = _Primitives.red700;
  static const statusActiveFg = _Primitives.green700;
  static const statusActiveBg = _Primitives.green100;
  static const statusUpcomingFg = _Primitives.blue700;
  static const statusUpcomingBg = _Primitives.blue100;
  static const statusPendingFg = _Primitives.amber700;
  static const statusPendingBg = _Primitives.amber100;
  static const statusExpiredFg = _Primitives.red700;
  static const statusExpiredBg = _Primitives.red100;
  static const statusPausedFg = _Primitives.violet700;
  static const statusPausedBg = _Primitives.violet100;
  static const statusNeutralFg = _Primitives.ink600;
  static const statusNeutralBg = _Primitives.ink100;
  static const chartWeight = _Primitives.orange600; // khác Figma
  static const chartFat = _Primitives.blue500;
  static const chartMuscle = _Primitives.green700; // khác Figma
  static const chartGrid = _Primitives.ink200;

  static const byName = <String, Color>{
    'bg/canvas': bgCanvas,
    'bg/surface': bgSurface,
    'bg/surface-muted': bgSurfaceMuted,
    'bg/structure': bgStructure,
    'bg/disabled': bgDisabled,
    'text/primary': textPrimary,
    'text/secondary': textSecondary,
    'text/tertiary': textTertiary,
    'text/on-brand': textOnBrand,
    'text/inverse': textInverse,
    'text/brand': textBrand,
    'text/disabled': textDisabled,
    'text/on-danger': textOnDanger,
    'border/default': borderDefault,
    'border/strong': borderStrong,
    'border/focus': borderFocus,
    'border/error': borderError,
    'border/input': borderInput,
    'brand/primary': brandPrimary,
    'brand/primary-hover': brandPrimaryHover,
    'brand/primary-pressed': brandPrimaryPressed,
    'brand/subtle': brandSubtle,
    'brand/indicator': brandIndicator,
    'icon/default': iconDefault,
    'icon/muted': iconMuted,
    'icon/brand': iconBrand,
    'icon/inverse': iconInverse,
    'danger/solid': dangerSolid,
    'status/active/fg': statusActiveFg,
    'status/active/bg': statusActiveBg,
    'status/upcoming/fg': statusUpcomingFg,
    'status/upcoming/bg': statusUpcomingBg,
    'status/pending/fg': statusPendingFg,
    'status/pending/bg': statusPendingBg,
    'status/expired/fg': statusExpiredFg,
    'status/expired/bg': statusExpiredBg,
    'status/paused/fg': statusPausedFg,
    'status/paused/bg': statusPausedBg,
    'status/neutral/fg': statusNeutralFg,
    'status/neutral/bg': statusNeutralBg,
    'chart/weight': chartWeight,
    'chart/fat': chartFat,
    'chart/muscle': chartMuscle,
    'chart/grid': chartGrid,
  };
}

/// Kiểu chữ theo tên Figma. `Web/*` và `Kiosk/*` chỉ có ở web.
abstract final class AppText {
  static const _body = 'BeVietnamPro';
  static const _metric = 'BarlowCondensed';

  static const metricXL = TextStyle(
    fontFamily: _metric,
    fontSize: 72,
    height: 76 / 72,
    fontWeight: FontWeight.w700,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const metricL = TextStyle(
    fontFamily: _metric,
    fontSize: 44,
    height: 48 / 44,
    fontWeight: FontWeight.w700,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const metricM = TextStyle(
    fontFamily: _metric,
    fontSize: 28,
    height: 32 / 28,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const mobileH1 = TextStyle(
    fontFamily: _body,
    fontSize: 26,
    height: 34 / 26,
    fontWeight: FontWeight.w700,
    letterSpacing: -0.01 * 26,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const mobileH2 = TextStyle(
    fontFamily: _body,
    fontSize: 20,
    height: 28 / 20,
    fontWeight: FontWeight.w600,
    letterSpacing: -0.005 * 20,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const mobileH3 = TextStyle(
    fontFamily: _body,
    fontSize: 17,
    height: 24 / 17,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const bodyL = TextStyle(
    fontFamily: _body,
    fontSize: 16,
    height: 24 / 16,
    fontWeight: FontWeight.w400,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const bodyLStrong = TextStyle(
    fontFamily: _body,
    fontSize: 16,
    height: 24 / 16,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const bodyM = TextStyle(
    fontFamily: _body,
    fontSize: 14,
    height: 20 / 14,
    fontWeight: FontWeight.w400,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const bodyMStrong = TextStyle(
    fontFamily: _body,
    fontSize: 14,
    height: 20 / 14,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const labelButton = TextStyle(
    fontFamily: _body,
    fontSize: 16,
    height: 24 / 16,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const labelBadge = TextStyle(
    fontFamily: _body,
    fontSize: 12,
    height: 16 / 12,
    fontWeight: FontWeight.w600,
    letterSpacing: 0.005 * 12,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const labelNav = TextStyle(
    fontFamily: _body,
    fontSize: 11,
    height: 14 / 11,
    fontWeight: FontWeight.w500,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const labelNavActive = TextStyle(
    fontFamily: _body,
    fontSize: 11,
    height: 14 / 11,
    fontWeight: FontWeight.w600,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const caption = TextStyle(
    fontFamily: _body,
    fontSize: 12,
    height: 16 / 12,
    fontWeight: FontWeight.w400,
    letterSpacing: 0,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );
  static const overline = TextStyle(
    fontFamily: _body,
    fontSize: 12,
    height: 16 / 12,
    fontWeight: FontWeight.w600,
    letterSpacing: 0.08 * 12,
    color: AppColors.textPrimary,
    leadingDistribution: TextLeadingDistribution.even,
  );

  static const byName = <String, TextStyle>{
    'Metric/XL': metricXL,
    'Metric/L': metricL,
    'Metric/M': metricM,
    'Mobile/H1': mobileH1,
    'Mobile/H2': mobileH2,
    'Mobile/H3': mobileH3,
    'Body/L': bodyL,
    'Body/L-Strong': bodyLStrong,
    'Body/M': bodyM,
    'Body/M-Strong': bodyMStrong,
    'Label/Button': labelButton,
    'Label/Badge': labelBadge,
    'Label/Nav': labelNav,
    'Label/Nav-Active': labelNavActive,
    'Caption': caption,
    'Overline': overline,
  };
}

abstract final class AppRadius {
  static const sm = Radius.circular(6);
  static const md = Radius.circular(10);
  static const lg = Radius.circular(16);
  static const xl = Radius.circular(24);
  static const full = Radius.circular(999);
}

abstract final class AppShadows {
  static const card = [
    BoxShadow(color: Color(0x0F0B1220), offset: Offset(0, 1), blurRadius: 2),
    BoxShadow(color: Color(0x140B1220), offset: Offset(0, 1), blurRadius: 3),
  ];
  static const raised = [
    BoxShadow(color: Color(0x0F0B1220), offset: Offset(0, 4), blurRadius: 8),
    BoxShadow(color: Color(0x0F0B1220), offset: Offset(0, 2), blurRadius: 4),
  ];
  static const overlay = [
    BoxShadow(color: Color(0x1F0B1220), offset: Offset(0, 12), blurRadius: 24),
    BoxShadow(color: Color(0x0F0B1220), offset: Offset(0, 4), blurRadius: 8),
  ];
}

/// `size/touch-min`.
const minTouchSize = 48.0;
