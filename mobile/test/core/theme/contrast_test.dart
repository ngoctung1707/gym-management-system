import 'dart:io';
import 'dart:math';

import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/theme/app_theme.dart';
import 'package:gym_mobile/core/theme/app_tokens.dart';
import 'package:material_ui/material_ui.dart';

/// Tỉ lệ tương phản theo WCAG 2.1, không làm tròn.
double contrast(Color a, Color b) {
  final (x, y) = (a.computeLuminance(), b.computeLuminance());
  return (max(x, y) + 0.05) / (min(x, y) + 0.05);
}

const toastBackgrounds = [
  'status/active/bg',
  'status/pending/bg',
  'status/expired/bg',
  'status/upcoming/bg',
];
const plainBackgrounds = [
  'bg/surface',
  'bg/canvas',
  'bg/surface-muted',
  'brand/subtle',
];

/// Chữ, cần 4,5:1. Không dựa vào ngoại lệ chữ lớn.
const text = {
  'text/primary': [...plainBackgrounds, ...toastBackgrounds],
  'text/secondary': ['bg/surface', 'bg/canvas'],
  'text/tertiary': plainBackgrounds,
  'text/brand': ['bg/surface', 'bg/canvas', 'brand/subtle'],
  'text/on-brand': [
    'brand/primary',
    'brand/primary-pressed',
    'brand/indicator',
  ],
  'text/on-danger': ['danger/solid'],
  'text/inverse': ['bg/structure'],
  'status/active/fg': ['status/active/bg'],
  'status/upcoming/fg': ['status/upcoming/bg'],
  'status/pending/fg': ['status/pending/bg'],
  'status/expired/fg': ['status/expired/bg', 'bg/surface', 'bg/canvas'],
  'status/paused/fg': ['status/paused/bg'],
  'status/neutral/fg': ['status/neutral/bg'],
};

/// Viền ô nhập, viền focus, biểu tượng và hình có ý nghĩa, cần 3:1.
const graphics = {
  'icon/default': ['bg/surface', 'bg/canvas'],
  'icon/brand': ['brand/subtle'],
  'icon/inverse': ['bg/structure'],
  'border/input': ['bg/surface', 'bg/canvas'],
  'border/focus': ['bg/surface', 'bg/canvas'],
  'border/error': ['bg/surface', 'bg/canvas'],
  'brand/indicator': plainBackgrounds,
  'chart/weight': ['bg/surface'],
  'chart/fat': ['bg/surface'],
  'chart/muscle': ['bg/surface'],
};

/// WCAG không đòi tương phản: đường trang trí và thành phần bị khóa.
const exempt = {
  'border/default',
  'border/strong',
  'chart/grid',
  'text/disabled',
  'bg/disabled',
};

void main() {
  test('công thức đúng với hai mốc của WCAG', () {
    const white = Color(0xFFFFFFFF);
    expect(contrast(const Color(0xFF000000), white), closeTo(21, 1e-9));
    expect(contrast(const Color(0xFF777777), white), closeTo(4.478, 5e-4));
  });

  // So giá trị chưa làm tròn: 4,499 là không đạt.
  for (final (table, min) in [(text, 4.5), (graphics, 3.0)]) {
    for (final MapEntry(key: fg, value: backgrounds) in table.entries) {
      for (final bg in backgrounds) {
        test('$fg trên $bg ≥ $min', () {
          final colors = AppColors.byName;
          expect(colors.keys, containsAll([fg, bg]));
          expect(contrast(colors[fg]!, colors[bg]!), greaterThanOrEqualTo(min));
        });
      }
    }
  }

  test('màu nào giao diện đang dùng cũng có trong các bảng trên', () {
    final known = {
      ...exempt,
      for (final table in [text, graphics]) ...[
        ...table.keys,
        ...table.values.expand((backgrounds) => backgrounds),
      ],
    };
    // `text/on-brand` là `AppColors.textOnBrand`.
    final names = {
      for (final name in AppColors.byName.keys)
        name.replaceAllMapped(
          RegExp('[/-]([a-z])'),
          (match) => match[1]!.toUpperCase(),
        ): name,
    };
    final used = {
      for (final file in Directory('lib').listSync(recursive: true))
        if (file is File &&
            file.path.endsWith('.dart') &&
            !file.path.endsWith('app_tokens.dart'))
          for (final match in RegExp(
            r'\bAppColors\.(\w+)',
          ).allMatches(file.readAsStringSync()))
            if (match[1] != 'byName') names[match[1]] ?? match[1]!,
    };
    expect(used.length, greaterThan(25));
    expect(used.difference(known), isEmpty);
  });

  test(
    'viền ô nhập, thanh tiến độ, tay kéo chọn chữ dùng màu đủ tương phản',
    () {
      final input = appTheme.inputDecorationTheme;
      expect(
        input.enabledBorder!.borderSide.color,
        AppColors.byName['border/input'],
      );
      expect(
        appTheme.progressIndicatorTheme.color,
        AppColors.byName['brand/indicator'],
      );
      expect(
        appTheme.textSelectionTheme.selectionHandleColor,
        AppColors.byName['brand/indicator'],
      );
    },
  );
}
