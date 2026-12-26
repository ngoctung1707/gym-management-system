import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';

/// `flutter test` chạy từ thư mục `mobile/`.
Map<String, String?> codesInSpec() {
  final lines = File('../docs/04-api.yaml').readAsLinesSync();
  final start = lines.indexOf('x-error-codes:');
  final entry = RegExp(r'^  ([A-Z0-9_]+): ');
  return {
    for (final line
        in lines.skip(start + 1).takeWhile((l) => l.startsWith('  ')))
      entry.firstMatch(line)!.group(1)!: line,
  };
}

ApiException problem(String code) => ApiException.fromBody(422, {
  'type': 'about:blank',
  'title': 'x',
  'status': 422,
  'code': code,
  'traceId': 'abc123',
});

void main() {
  test('mọi mã trong x-error-codes đều có câu báo lỗi đúng như tài liệu', () {
    final codes = codesInSpec();
    expect(codes, isNotEmpty);
    codes.forEach((code, line) {
      expect(line, contains(describeError(problem(code))), reason: code);
    });
    expect(
      codes.keys
          .where((code) => code != 'INTERNAL_ERROR')
          .map((code) => describeError(problem(code))),
      isNot(contains('Có lỗi xảy ra, vui lòng thử lại')),
    );
  });

  test('mã lạ: câu chung; traceId chỉ nằm trong đối tượng lỗi', () {
    final error = problem('MA_CHUA_CO');
    expect(describeError(error), 'Có lỗi xảy ra, vui lòng thử lại');
    expect(error.traceId, 'abc123');
  });

  test('phản hồi lỗi không theo mẫu Problem: câu chung', () {
    for (final body in [
      null,
      '<html>',
      <String, Object?>{'status': 400},
    ]) {
      expect(
        describeError(ApiException.fromBody(400, body)),
        'Có lỗi xảy ra, vui lòng thử lại',
      );
    }
  });

  test('mất mạng và lỗi không phải của API', () {
    expect(
      describeError(const ApiException.network()),
      contains('Không kết nối được'),
    );
    expect(describeError(StateError('x')), 'Có lỗi xảy ra, vui lòng thử lại');
  });
}
