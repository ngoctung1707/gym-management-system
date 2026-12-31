import 'dart:convert';
import 'dart:typed_data';

import 'package:dio/dio.dart';

import 'api_exception.dart';
import 'generated/exports.dart';
import 'page.dart';
import 'refresh_token_store.dart';
import 'session.dart';

/// Địa chỉ gốc của API, ví dụ `http://localhost:8080/api`, truyền khi chạy hoặc đóng gói bằng
/// `--dart-define=API_BASE_URL=...`. Xem `mobile/README.md`.
String apiBaseUrlFromEnvironment() {
  const value = String.fromEnvironment('API_BASE_URL');
  if (value.isEmpty) {
    throw StateError(
      'Chưa có API_BASE_URL, hãy chạy với --dart-define=API_BASE_URL=...',
    );
  }
  return value;
}

/// Đọc JSON là một đối tượng: `decode: objectOf(Me.fromJson)`.
T Function(Object? json) objectOf<T>(
  T Function(Map<String, Object?> json) fromJson,
) =>
    (json) => fromJson(json! as Map<String, Object?>);

/// Đọc JSON là một danh sách đối tượng.
List<T> Function(Object? json) listOf<T>(
  T Function(Map<String, Object?> json) fromJson,
) =>
    (json) => (json! as List<Object?>).map(objectOf(fromJson)).toList();

/// Đọc JSON là một trang: `decode: pageOf(ExerciseSummary.fromJson)`.
Page<T> Function(Object? json) pageOf<T>(
  T Function(Map<String, Object?> json) fromJson,
) => objectOf(
  (json) => Page(
    items: listOf(fromJson)(json['items']),
    page: json['page']! as int,
    size: json['size']! as int,
    totalItems: json['totalItems']! as int,
    totalPages: json['totalPages']! as int,
  ),
);

/// Gọi API, tự làm mới phiên khi access token hết hạn.
///
/// `Dio` không để lộ ra ngoài và không gắn bộ ghi log: nội dung và header có mật khẩu, token.
class ApiClient {
  ApiClient({
    required String baseUrl,
    required RefreshTokenStore store,
    HttpClientAdapter? adapter,
  }) : _dio = Dio(
         BaseOptions(
           baseUrl: baseUrl.replaceFirst(RegExp(r'/+$'), ''),
           connectTimeout: const Duration(seconds: 10),
           receiveTimeout: const Duration(seconds: 30),
           responseType: ResponseType.bytes,
           followRedirects: false,
           validateStatus: (_) => true,
         ),
       ) {
    if (adapter != null) {
      _dio.httpClientAdapter = adapter;
    }
    session = Session(
      store: store,
      requestRefresh: (token) => _sendAuth(
        '/auth/refresh',
        RefreshRequest(refreshToken: token).toJson(),
      ),
    );
  }

  final Dio _dio;
  late final Session session;

  /// Địa chỉ đầy đủ của tệp mà API trả dạng `/api/files/…`, tính từ gốc của máy chủ API.
  Uri fileUrl(String url) => Uri.parse(_dio.options.baseUrl).resolve(url);

  /// Yêu cầu trả JSON. Endpoint trả 204 thì `decode` nhận `null`.
  ///
  /// [body] là dữ liệu JSON hoặc `FormData`. Giá trị `null` trong [query] được bỏ qua.
  Future<T> request<T>(
    String method,
    String path, {
    required T Function(Object? json) decode,
    Map<String, Object?> query = const {},
    Object? body,
  }) => _authorized(
    (credential) async => _decode(
      await _send(
        method,
        path,
        query: query,
        body: body,
        credential: credential,
      ),
      decode,
    ),
  );

  /// Nội dung của một tệp.
  Future<Uint8List> download(String path) => _authorized(
    (credential) async =>
        (await _send('GET', path, credential: credential)).bytes,
  );

  /// Gọi khi mở ứng dụng. Mất mạng thì ném lỗi và trạng thái vẫn là [SessionUnknown], gọi lại được.
  Future<SessionState> restore() async {
    if (session.state.value is SessionUnknown) {
      try {
        await session.renew(session.credential);
      } on ApiException {
        if (!_signedOut) {
          rethrow;
        }
      }
    }
    return session.state.value;
  }

  Future<Me> login({
    required String identifier,
    required String password,
    String? deviceName,
  }) => session.runExclusive(() async {
    final next = await _sendAuth(
      '/auth/login',
      LoginRequest(
        identifier: identifier,
        password: password,
        deviceName: deviceName == null ? null : _fitDeviceName(deviceName),
      ).toJson(),
    );
    await session.start(next);
    return next.user;
  });

  /// Gửi mã xác thực tới email. Chưa có phiên cho tới khi [verifyRegistration].
  Future<OtpSent> registerMember(RegisterRequest request) async => _decode(
    await _send('POST', '/auth/register', body: request.toJson()),
    objectOf(OtpSent.fromJson),
  );

  Future<OtpSent> resendOtp(String email) async => _decode(
    await _send(
      'POST',
      '/auth/otp/resend',
      body: OtpResendRequest(email: email).toJson(),
    ),
    objectOf(OtpSent.fromJson),
  );

  Future<Me> verifyRegistration({
    required String email,
    required String code,
  }) => session.runExclusive(() async {
    final next = await _sendAuth(
      '/auth/register/verify',
      OtpVerifyRequest(email: email, code: code).toJson(),
    );
    await session.start(next);
    return next.user;
  });

  Future<Me> changePassword({
    required String currentPassword,
    required String newPassword,
  }) => _authorized((credential) async {
    final next = await _sendAuth(
      '/auth/password/change',
      PasswordChangeRequest(
        currentPassword: currentPassword,
        newPassword: newPassword,
      ).toJson(),
      credential: credential,
    );
    await session.replace(next);
    return next.user;
  }, exclusive: true);

  /// Lỗi mạng thì ném lỗi và giữ phiên: backend chưa thu hồi thì chưa phải là đăng xuất.
  Future<void> logout() async {
    if (_signedOut) {
      return;
    }
    try {
      await _authorized((credential) async {
        await _send('POST', '/auth/logout', credential: credential);
        await session.end();
      }, exclusive: true);
    } on ApiException {
      if (!_signedOut) {
        rethrow;
      }
    }
  }

  Future<Me> getMe() => request('GET', '/me', decode: objectOf(Me.fromJson));

  Future<List<MembershipPackage>> listPackages() =>
      request('GET', '/packages', decode: listOf(MembershipPackage.fromJson));

  Future<PackageDetail> getPackage(int id) =>
      request('GET', '/packages/$id', decode: objectOf(PackageDetail.fromJson));

  Future<CurrentMembership> getCurrentMembership() => request(
    'GET',
    '/me/memberships/current',
    decode: objectOf(CurrentMembership.fromJson),
  );

  Future<Membership> registerMembership(int packageId) => request(
    'POST',
    '/me/memberships',
    body: RegisterMembershipRequest(packageId: packageId).toJson(),
    decode: objectOf(Membership.fromJson),
  );

  Future<Membership> cancelPendingMembership(int id) => request(
    'POST',
    '/me/memberships/$id/cancel',
    decode: objectOf(Membership.fromJson),
  );

  Future<PaymentCheckout> createPayment(int membershipId) => request(
    'POST',
    '/me/payments',
    body: CreatePaymentRequest(
      membershipId: membershipId,
      method: CreatePaymentRequestMethod.vnpay,
    ).toJson(),
    decode: objectOf(PaymentCheckout.fromJson),
  );

  Future<PaymentDetail> getMyPayment(String transactionRef) => request(
    'GET',
    '/me/payments/${Uri.encodeComponent(transactionRef)}',
    decode: objectOf(PaymentDetail.fromJson),
  );

  Future<FaceDataStatus> getFaceDataStatus() => request(
    'GET',
    '/me/face-data',
    decode: objectOf(FaceDataStatus.fromJson),
  );

  /// [images] là ba ảnh JPEG.
  Future<FaceDataStatus> enrollFace(
    List<Uint8List> images, {
    required bool consentAccepted,
  }) {
    final body = FormData.fromMap({'consentAccepted': consentAccepted});
    for (final (index, image) in images.indexed) {
      body.files.add(
        MapEntry(
          'images',
          MultipartFile.fromBytes(
            image,
            filename: 'anh-${index + 1}.jpg',
            contentType: DioMediaType('image', 'jpeg'),
          ),
        ),
      );
    }
    return request(
      'POST',
      '/me/face-data',
      body: body,
      decode: objectOf(FaceDataStatus.fromJson),
    );
  }

  /// Mới nhất trước.
  Future<List<BodyMetric>> listMyBodyMetrics() =>
      request('GET', '/me/body-metrics', decode: listOf(BodyMetric.fromJson));

  Future<BodyAssessment> getMyBodyAssessment() => request(
    'GET',
    '/me/body-assessment',
    decode: objectOf(BodyAssessment.fromJson),
  );

  Future<BodyMetricSaved> createBodyMetric(BodyMetricRequest metric) => request(
    'POST',
    '/me/body-metrics',
    body: metric.toJson(),
    decode: objectOf(BodyMetricSaved.fromJson),
  );

  Future<List<MuscleGroup>> listMuscleGroups() =>
      request('GET', '/muscle-groups', decode: listOf(MuscleGroup.fromJson));

  Future<List<Equipment>> listEquipment() =>
      request('GET', '/equipment', decode: listOf(Equipment.fromJson));

  Future<Page<ExerciseSummary>> searchExercises({
    String? q,
    String? muscleGroup,
    int? equipmentId,
    Level? difficulty,
    int page = 0,
  }) => request(
    'GET',
    '/exercises',
    query: {
      'q': q,
      'muscleGroup': muscleGroup,
      'equipmentId': equipmentId,
      'difficulty': difficulty?.value,
      'page': page,
    },
    decode: pageOf(ExerciseSummary.fromJson),
  );

  Future<ExerciseDetail> getExercise(int id) => request(
    'GET',
    '/exercises/$id',
    decode: objectOf(ExerciseDetail.fromJson),
  );

  Future<List<TrainingGoalOption>> listTrainingGoals() => request(
    'GET',
    '/training-goals',
    decode: listOf(TrainingGoalOption.fromJson),
  );

  Future<TrainingProfile> getTrainingProfile() => request(
    'GET',
    '/me/training-profile',
    decode: objectOf(TrainingProfile.fromJson),
  );

  Future<TrainingProfile> saveTrainingProfile(TrainingProfileRequest profile) =>
      request(
        'PUT',
        '/me/training-profile',
        body: profile.toJson(),
        decode: objectOf(TrainingProfile.fromJson),
      );

  Future<SplitOptions> getSplitOptions() => request(
    'GET',
    '/me/workout-plans/split-options',
    decode: objectOf(SplitOptions.fromJson),
  );

  Future<PlanGeneration> requestWorkoutPlan(int splitId) => request(
    'POST',
    '/me/workout-plans/generations',
    body: WorkoutGenerationRequest(splitId: splitId).toJson(),
    decode: objectOf(PlanGeneration.fromJson),
  );

  Future<PlanGeneration> getPlanGeneration(int id) => request(
    'GET',
    '/me/plan-generations/$id',
    decode: objectOf(PlanGeneration.fromJson),
  );

  Future<List<WorkoutPlanSummary>> listMyWorkoutPlans() => request(
    'GET',
    '/me/workout-plans',
    decode: listOf(WorkoutPlanSummary.fromJson),
  );

  Future<WorkoutPlanDetail> getMyWorkoutPlan(int id) => request(
    'GET',
    '/me/workout-plans/$id',
    decode: objectOf(WorkoutPlanDetail.fromJson),
  );

  /// Chỉ gọi khi hội viên đã đánh dấu ô xác nhận lưu ý an toàn (NFR-04).
  Future<WorkoutPlanSummary> applyWorkoutPlan(int id) => request(
    'POST',
    '/me/workout-plans/$id/apply',
    body: const ApplyPlanRequest(disclaimerAccepted: true).toJson(),
    decode: objectOf(WorkoutPlanSummary.fromJson),
  );

  bool get _signedOut => session.state.value is SignedOut;

  /// Gửi bằng access token hiện tại; bị từ chối vì token hết hạn thì đợi token mới rồi gửi lại đúng một lần. [exclusive]
  /// dành cho yêu cầu thay phiên: mỗi lần gửi là một lượt riêng, nhờ vậy lần làm mới ở giữa không chồng lên nó.
  Future<T> _authorized<T>(
    Future<T> Function(Credential credential) send, {
    bool exclusive = false,
  }) async {
    var used = session.credential;
    ApiException? rejection;
    Future<T> attempt() async {
      // Lấy khi đã tới lượt: trong lúc chờ, phiên có thể đã sang lần đăng nhập khác.
      final credential = session.credential;
      if (rejection != null && credential.generation != used.generation) {
        throw rejection;
      }
      used = credential;
      return send(credential);
    }

    Future<T> run() => exclusive ? session.runExclusive(attempt) : attempt();
    try {
      return await run();
    } on ApiException catch (e) {
      if (e.code != ApiException.unauthenticatedCode || _signedOut) {
        rethrow;
      }
      rejection = e;
    }
    await session.renew(used);
    return run();
  }

  /// Các yêu cầu trả về phiên mới. `X-Client-Type` để nhận refresh token trong nội dung, không qua cookie.
  Future<AuthSession> _sendAuth(
    String path,
    Object body, {
    Credential? credential,
  }) async {
    final reply = await _send(
      'POST',
      path,
      body: body,
      credential: credential,
      headers: {'X-Client-Type': 'mobile'},
    );
    final next = _decode(reply, objectOf(AuthSession.fromJson));
    if (next.refreshToken == null) {
      throw ApiException.fromBody(reply.status, null);
    }
    return next;
  }

  Future<_Reply> _send(
    String method,
    String path, {
    Map<String, Object?> query = const {},
    Object? body,
    Credential? credential,
    Map<String, String> headers = const {},
  }) async {
    // Đường dẫn đầy đủ sẽ gửi token tới máy chủ khác.
    if (!path.startsWith('/')) {
      throw ArgumentError.value(path, 'path', 'Phải bắt đầu bằng /');
    }
    final accessToken = credential?.accessToken;
    final bearer = accessToken == null ? null : 'Bearer $accessToken';
    final Response<List<int>> response;
    try {
      response = await _dio.request<List<int>>(
        path,
        // FormData chỉ gửi được một lần, bản sao để dành cho lần gửi lại.
        data: body is FormData ? body.clone() : body,
        queryParameters: {
          for (final MapEntry(:key, :value) in query.entries) key: ?value,
        },
        options: Options(
          method: method,
          headers: {...headers, 'Authorization': ?bearer},
        ),
      );
    } on DioException {
      // Không kèm lỗi gốc: DioException giữ cả header và nội dung của yêu cầu.
      throw const ApiException.network();
    }
    final reply = _Reply(
      response.statusCode ?? 0,
      Uint8List.fromList(response.data ?? const []),
    );
    if (reply.status >= 200 && reply.status < 300) {
      return reply;
    }
    final error = ApiException.fromBody(reply.status, reply.tryJson());
    if (error.code == ApiException.passwordChangeRequiredCode) {
      session.notifyPasswordChangeRequired();
    }
    throw error;
  }

  T _decode<T>(_Reply reply, T Function(Object? json) decode) {
    try {
      return decode(reply.status == 204 ? null : reply.json());
    } on Object {
      // Nội dung khác tài liệu: HTML của máy chủ trung gian, thiếu trường, giá trị enum chưa biết.
      throw ApiException.fromBody(reply.status, null);
    }
  }
}

class _Reply {
  const _Reply(this.status, this.bytes);

  final int status;
  final Uint8List bytes;

  Object? json() => jsonDecode(utf8.decode(bytes));

  Object? tryJson() {
    try {
      return json();
    } on FormatException {
      return null;
    }
  }
}

/// Backend trả 400 khi tên dài quá 120 ký tự hoặc có ký tự điều khiển.
String _fitDeviceName(String name) {
  const maxLength = 120;
  final clean = name.replaceAll(RegExp(r'[\x00-\x1F\x7F]'), ' ');
  if (clean.length <= maxLength) {
    return clean;
  }
  // Không cắt đôi ký tự gồm hai đơn vị UTF-16, ví dụ emoji.
  final splitsPair = (clean.codeUnitAt(maxLength - 1) & 0xFC00) == 0xD800;
  return clean.substring(0, splitsPair ? maxLength - 1 : maxLength);
}
