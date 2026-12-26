import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/api/api.dart';

/// Một endpoint phân trang: kiểu của phần tử và một phần tử mẫu chỉ có các trường bắt buộc.
class Paged<T> {
  const Paged(this.fromJson, this.sample);

  final T Function(Map<String, Object?> json) fromJson;
  final Map<String, Object?> sample;

  String get itemType => '$T';

  Page<T> decode(Object? json) => pageOf(fromJson)(json);
}

const time = '2026-12-27T08:00:00+07:00';
const member = {'memberId': 1, 'memberCode': 'HV001', 'fullName': 'An'};
const muscle = {'id': 1, 'code': 'CHEST', 'name': 'Ngực'};
const exercise = {
  'id': 1,
  'name': 'Bench Press',
  'nameVi': 'Đẩy ngực',
  'category': 'STRENGTH',
  'difficulty': 'BEGINNER',
  'impactLevel': 'LOW',
  'measurementType': 'REPS',
  'primaryMuscles': [muscle],
  'equipmentNames': ['Tạ đòn'],
  'hasVideo': false,
  'isFavorite': false,
};

/// Thêm endpoint phân trang vào `04-api.yaml` thì thêm một dòng ở đây.
final endpoints = <String, Paged<Object>>{
  'listMyPayments': Paged<PaymentDetail>(PaymentDetail.fromJson, {
    'id': 1,
    'transactionRef': 'GD1',
    'method': 'VNPAY',
    'status': 'PENDING',
    'amount': 1500000,
    'originalAmount': 1500000,
    'discountAmount': 0,
    'refundRequired': false,
    'createdAt': time,
    'membership': {
      'id': 1,
      'package': {
        'id': 1,
        'name': 'Gói tháng',
        'durationDays': 30,
        'price': 1500000,
        'ptSessionCount': 0,
        'maxFreezeDays': 0,
      },
      'status': 'PENDING_PAYMENT',
      'price': 1500000,
      'startDate': '2026-12-27',
      'endDate': '2027-01-26',
      'createdAt': time,
    },
  }),
  'listPayments': Paged<AdminPayment>(AdminPayment.fromJson, {
    'id': 1,
    'transactionRef': 'GD1',
    'method': 'VNPAY',
    'status': 'PENDING',
    'amount': 1500000,
    'refundRequired': false,
    'createdAt': time,
    'member': member,
    'packageName': 'Gói tháng',
  }),
  'listCheckIns': Paged<CheckInFeedItem>(CheckInFeedItem.fromJson, {
    'occurredAt': time,
    'result': 'ACCEPTED',
    'method': 'FACE',
  }),
  'listAbsentMembers': Paged<AbsentMember>(AbsentMember.fromJson, {
    'member': member,
    'daysAbsent': 7,
    'tier': 1,
    'packageName': 'Gói tháng',
    'membershipEndDate': '2027-01-26',
    'canReceiveMotivation': true,
  }),
  'listInBodyImports': Paged<InBodyImport>(InBodyImport.fromJson, {
    'id': 1,
    'fileName': 'inbody.csv',
    'status': 'PREVIEW',
    'totalRows': 1,
    'validRows': 1,
    'duplicateRows': 0,
    'errorRows': 0,
    'importedRows': 0,
    'importedBy': 'Admin',
    'createdAt': time,
  }),
  'searchExercises': Paged<ExerciseSummary>(ExerciseSummary.fromJson, exercise),
  'listManagedExercises': Paged<ManagedExercise>(ManagedExercise.fromJson, {
    'detail': {
      'summary': exercise,
      'instructions': 'Nằm trên ghế',
      'perSide': false,
      'secondaryMuscles': <Object?>[],
      'contraindications': <Object?>[],
    },
    'status': 'DRAFT',
    'createdByName': 'PT Bình',
    'duplicateOf': <Object?>[],
    'canEdit': true,
  }),
  'listNotifications': Paged<Notification>(Notification.fromJson, {
    'id': 1,
    'type': 'PAYMENT_SUCCEEDED',
    'title': 'Thanh toán',
    'body': 'Đã thanh toán',
    'data': <String, Object?>{},
    'createdAt': time,
  }),
  'listMembers': Paged<MemberRow>(MemberRow.fromJson, {
    'member': member,
    'userStatus': 'PENDING_VERIFICATION',
  }),
  'listConsultationRequests': Paged<ConsultationRequest>(
    ConsultationRequest.fromJson,
    {
      'id': 1,
      'fullName': 'Chi',
      'phone': '0900000000',
      'status': 'NEW',
      'createdAt': time,
    },
  ),
};

const pageFields = ['items', 'page', 'size', 'totalItems', 'totalPages'];

/// Phần mô tả của từng `operationId`. Đọc theo thụt lề nên không cần thêm thư viện YAML.
Map<String, String> operationsIn(String spec) {
  final result = <String, String>{};
  String? current;
  for (final line in spec.split(RegExp(r'\r?\n'))) {
    if (RegExp(r'^ {0,4}\S').hasMatch(line)) {
      current = null;
    } else if (RegExp(r'^ {6}operationId: (\w+)').firstMatch(line)
        case final match?) {
      current = match.group(1);
      result[current!] = '';
    } else if (current != null) {
      result[current] = '${result[current]}$line\n';
    }
  }
  return result;
}

/// Có tham số trang, có trường phân trang, hoặc trả một đối tượng khai báo ngay trong response: bộ sinh mã Dart bỏ qua
/// loại cuối nên mobile không có kiểu để đọc.
bool needsPage(String operation) => [
  RegExp(r'parameters/Page\b|name: page\b|\btotal(Items|Pages)\b'),
  RegExp(r'^ {14}schema:\s*(\{|\n {16})type: object', multiLine: true),
].any((pattern) => pattern.hasMatch(operation));

Set<String> pagedIn(String spec) => {
  for (final MapEntry(:key, :value) in operationsIn(spec).entries)
    if (needsPage(value)) key,
};

void main() {
  /// `flutter test` chạy từ thư mục `mobile/`.
  final spec = File('../docs/04-api.yaml').readAsStringSync();
  Map<String, Object?> pageJson(List<Object?> items) => {
    'items': items,
    'page': 2,
    'size': 20,
    'totalItems': 41,
    'totalPages': 3,
  };

  test('mọi endpoint phân trang trong 04-api.yaml đều có ở đây', () {
    expect(pagedIn(spec), endpoints.keys.toSet());
  });

  test('endpoint phân trang mới bị phát hiện, viết theo kiểu nào cũng vậy', () {
    const operation = '''
  /moi:
    get:
      operationId: moi
''';
    const response = '''
      responses:
        '200':
          content:
            application/json:
''';
    for (final added in [
      "      parameters:\n      - {\$ref: '#/components/parameters/Page'}\n",
      '      parameters:\n      - name: page\n        in: query\n',
      '$response              schema:\n                type: object\n',
      '$response              schema: {type: object, properties: {}}\n',
    ]) {
      expect(pagedIn('paths:\n$operation$added'), {'moi'}, reason: added);
    }
    expect(
      pagedIn(
        "paths:\n$operation$response              schema: {\$ref: '#/components/schemas/Me'}\n",
      ),
      isEmpty,
    );
  });

  endpoints.forEach((name, endpoint) {
    test('$name: đọc được, đúng kiểu phần tử và đúng các trường của trang', () {
      final operation = operationsIn(spec)[name]!;
      final fields = RegExp(
        r'^ {18}(\w+):',
        multiLine: true,
      ).allMatches(operation).map((match) => match.group(1));
      expect(fields, pageFields);
      expect(operation, contains('required: [${pageFields.join(', ')}]'));
      expect(
        RegExp(r"items: \{\$ref: '#/components/schemas/(\w+)'\}")
            .firstMatch(operation)
            ?.group(1),
        endpoint.itemType,
      );

      final page = endpoint.decode(pageJson([endpoint.sample]));
      expect(page.items.single.runtimeType.toString(), endpoint.itemType);
      expect(
        [page.page, page.size, page.totalItems, page.totalPages],
        [2, 20, 41, 3],
      );
      expect(endpoint.decode(pageJson([])).items, isEmpty);
    });
  });

  test(
    'thiếu trường của trang hoặc phần tử sai thì báo lỗi, không trả trang rỗng',
    () {
      final decode = pageOf(MemberRow.fromJson);
      for (final field in pageFields) {
        expect(
          () => decode(pageJson([])..remove(field)),
          throwsA(isA<TypeError>()),
          reason: field,
        );
      }
      expect(() => decode(pageJson([<String, Object?>{}])), throwsA(anything));
      expect(() => decode(<Object?>[]), throwsA(isA<TypeError>()));
    },
  );
}
