import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/theme/app_tokens.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  // Chỉ đọc tệp Figma như văn bản, không chạy.
  final figma = File('../docs/figma/gym-design-system.js').readAsStringSync();
  Iterable<RegExpMatch> rows(String pattern) =>
      RegExp(pattern, multiLine: true).allMatches(figma);

  final primitives = {
    for (final family in rows(r'^ {2}(\w+): \{ ((?:\d+: "#\w{6}"(?:, )?)+) \}'))
      for (final step in RegExp(r'(\d+): "#(\w{6})"').allMatches(family[2]!))
        '${family[1]}/${step[1]}': Color(
          0xFF000000 | int.parse(step[2]!, radix: 16),
        ),
  };

  test('màu khớp với tệp Figma, trừ nhóm chỉ dùng ở Kiosk và các màu ở 06', () {
    final expected = {
      for (final row in rows(r'^ {2}\["([\w/-]+)", "(\w+/\d+)"'))
        if (!row[1]!.startsWith('kiosk/')) row[1]!: primitives[row[2]]!,
    };
    expect(expected, hasLength(42));
    // Khác Figma để đạt WCAG 2.1 AA, xem docs/06-anh-xa-giao-dien.md mục 3.
    expect(AppColors.byName, {
      ...expected,
      'text/tertiary': const Color(0xFF657081),
      'chart/weight': primitives['orange/600'],
      'chart/muscle': primitives['green/700'],
      'border/input': const Color(0xFF89929F),
      'brand/indicator': primitives['orange/600'],
    });
  });

  test('kiểu chữ khớp với tệp Figma, trừ nhóm chỉ dùng ở web và Kiosk', () {
    const weights = {
      'Regular': FontWeight.w400,
      'Medium': FontWeight.w500,
      'SemiBold': FontWeight.w600,
      'Bold': FontWeight.w700,
    };
    final names = <String>{};
    for (final row in rows(
      r'^ {2}\["([\w/-]+)", (BV|BC), "(\w+)", (\d+), (\d+), (-?[\d.]+), "(\w+)"',
    )) {
      final name = row[1]!;
      if (name.startsWith('Web/') || name.startsWith('Kiosk/')) continue;
      names.add(name);
      final style = AppText.byName[name]!;
      final size = double.parse(row[4]!);
      expect(
        style.fontFamily,
        {'BV': 'BeVietnamPro', 'BC': 'BarlowCondensed'}[row[2]],
      );
      expect(style.fontWeight, weights[row[3]], reason: name);
      expect(style.fontSize, size, reason: name);
      expect(
        style.height! * size,
        closeTo(double.parse(row[5]!), 0.001),
        reason: name,
      );
      // Bỏ trống thì chữ thừa hưởng giãn cách mặc định của Material.
      expect(style.letterSpacing, isNotNull, reason: name);
      expect(
        style.letterSpacing!,
        closeTo(double.parse(row[6]!) / 100 * size, 0.001),
        reason: name,
      );
    }
    expect(names, hasLength(16));
    expect(AppText.byName.keys.toSet(), names);
  });

  test('mọi độ đậm được dùng đều có tệp phông trong repo', () {
    // Git trên Windows có thể đổi xuống dòng thành CRLF.
    final pubspec = File('pubspec.yaml')
        .readAsStringSync()
        .replaceAll('\r\n', '\n');
    for (final MapEntry(:key, :value) in AppText.byName.entries) {
      const names = {
        400: 'Regular',
        500: 'Medium',
        600: 'SemiBold',
        700: 'Bold',
      };
      final path =
          'assets/fonts/${value.fontFamily}-${names[value.fontWeight!.value]}.ttf';
      expect(File(path).existsSync(), isTrue, reason: '$key cần $path');
      expect(
        pubspec,
        contains('asset: $path\n          weight: ${value.fontWeight!.value}'),
      );
    }
  });

  test('mã giao diện không tự ghi màu, cỡ chữ, phông chữ', () {
    final raw = RegExp(
      r'\bColor(\(|\.from)|\b(Cupertino)?Colors\.|\bHSLColor|\bHSVColor|\bTextStyle\(|'
      r'\bfont(Size|Family|Weight)\s*:|\bletterSpacing\s*:',
    );
    final offenders = [
      for (final file in Directory('lib').listSync(recursive: true))
        if (file is File &&
            file.path.endsWith('.dart') &&
            !file.uri.path.contains('/core/theme/') &&
            !file.uri.path.contains('/generated/'))
          for (final (index, line) in file.readAsLinesSync().indexed)
            if (raw.hasMatch(line)) '${file.path}:${index + 1} ${line.trim()}',
    ];
    expect(offenders, isEmpty);
    expect(raw.hasMatch('color: Color(0xFFFF6B2C)'), isTrue);
    expect(raw.hasMatch('color: Colors.red'), isTrue);
    expect(raw.hasMatch('style: TextStyle(fontSize: 13)'), isTrue);
    expect(raw.hasMatch('color: AppColors.textPrimary'), isFalse);
  });
}
