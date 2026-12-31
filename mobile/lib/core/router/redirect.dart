import '../api/api.dart';

abstract final class Routes {
  /// Chờ khôi phục phiên.
  static const start = '/';
  static const welcome = '/welcome';
  static const login = '/login';
  static const register = '/register';
  static const verifyEmail = '/register/verify';
  static const terms = '/terms';

  /// Admin đăng nhập trên điện thoại.
  static const useWeb = '/use-web';
  static const memberHome = '/member/home';
  static const memberSchedule = '/member/schedule';
  static const memberCheckIn = '/member/check-in';
  static const memberFaceEnroll = '/member/face/enroll';
  static const memberBody = '/member/body';
  static const memberBodyNew = '/member/body/new';
  static const memberAccount = '/member/account';
  static const memberPassword = '/member/account/password';
  static const memberPackages = '/member/packages';
  static const memberExercises = '/member/exercises';
  static String memberExercise(int id) => '$memberExercises/$id';
  static String memberPackage(int id) => '$memberPackages/$id';
  static String memberCheckout(int membershipId) =>
      '/member/checkout/$membershipId';
  static String memberPayment(String transactionRef) =>
      '/member/payment/$transactionRef';
  static const memberTrainingProfile = '/member/training-profile';

  /// Mở thẳng một bước của hồ sơ tập, từ 1 đến 4.
  static String memberTrainingProfileAt(int step) =>
      '$memberTrainingProfile?step=$step';
  static const memberPlan = '/member/plan';
  static const memberPlanSplit = '$memberPlan/split';
  static String memberPlanGenerating(int generationId) =>
      '$memberPlan/generating/$generationId';
  static String memberPlanPreview(int planId) => '$memberPlan/$planId/preview';
  static const trainerToday = '/trainer/today';
}

/// Dạng của mọi mã giao dịch. Mã trong liên kết là do bên ngoài đưa vào.
final _transactionRef = RegExp(r'^[A-Za-z0-9-]{1,40}$');

bool isTransactionRef(String text) => _transactionRef.hasMatch(text);

/// Màn ứng với liên kết `gym://payment/<mã>` mà trang quay về từ VNPay mở, `null` nếu không phải liên kết đó.
String? paymentLinkOf(Uri link) => switch (link) {
  Uri(scheme: 'gym', host: 'payment', pathSegments: [final ref])
      when isTransactionRef(ref) =>
    Routes.memberPayment(ref),
  _ => null,
};

/// Các màn dành cho người chưa đăng nhập.
const _signedOutPaths = {
  Routes.welcome,
  Routes.login,
  Routes.register,
  Routes.verifyEmail,
  Routes.terms,
};

/// Nơi phải chuyển tới khi đang mở [path], `null` là được ở lại.
///
/// Địa chỉ mở từ bên ngoài ứng dụng cũng đi qua đây, nên mỗi vai trò chỉ vào được khu vực của mình.
String? redirectFor({
  required SessionState state,
  required bool mustChangePassword,
  required String path,
}) {
  final target = switch (state) {
    SessionUnknown() => Routes.start,
    SignedOut() => _signedOutPaths.contains(path) ? null : Routes.welcome,
    SignedIn(:final user) => switch (user.role) {
      RoleCode.admin => Routes.useWeb,
      RoleCode.trainer =>
        path.startsWith('/trainer/') ? null : Routes.trainerToday,
      RoleCode.member when mustChangePassword => Routes.memberPassword,
      RoleCode.member => path.startsWith('/member/') ? null : Routes.memberHome,
    },
  };
  return target == path ? null : target;
}
