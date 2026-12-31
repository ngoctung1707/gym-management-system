import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../features/account/presentation/account_screen.dart';
import '../../features/account/presentation/change_password_screen.dart';
import '../../features/auth/presentation/login_screen.dart';
import '../../features/auth/presentation/register_screen.dart';
import '../../features/auth/presentation/start_screen.dart';
import '../../features/auth/presentation/terms_screen.dart';
import '../../features/auth/presentation/use_web_screen.dart';
import '../../features/auth/presentation/verify_email_screen.dart';
import '../../features/auth/presentation/welcome_screen.dart';
import '../../features/body/presentation/body_metric_form_screen.dart';
import '../../features/body/presentation/body_tab.dart';
import '../../features/check_in/presentation/check_in_tab.dart';
import '../../features/check_in/presentation/face_enroll_screen.dart';
import '../../features/exercise/presentation/exercise_detail_screen.dart';
import '../../features/exercise/presentation/exercises_screen.dart';
import '../../features/home/presentation/coming_soon_tab.dart';
import '../../features/home/presentation/home_screen.dart';
import '../../features/home/presentation/member_shell.dart';
import '../../features/membership/presentation/checkout_screen.dart';
import '../../features/membership/presentation/package_detail_screen.dart';
import '../../features/membership/presentation/packages_screen.dart';
import '../../features/payment/presentation/payment_screen.dart';
import '../../features/plan/presentation/my_plans_screen.dart';
import '../../features/plan/presentation/plan_generating_screen.dart';
import '../../features/plan/presentation/plan_preview_screen.dart';
import '../../features/plan/presentation/split_screen.dart';
import '../../features/plan/presentation/training_profile_screen.dart';
import '../api/api.dart';
import '../session/session_providers.dart';
import '../widgets/app_button.dart';
import '../widgets/state_block.dart';
import 'redirect.dart';

/// Địa chỉ mở đầu tiên. Ứng dụng được mở bằng liên kết thì là liên kết đó, xem `main.dart`.
final firstLocationProvider = Provider<String>((ref) => Routes.start);

final routerProvider = Provider<GoRouter>((ref) {
  final session = ref.watch(apiClientProvider).session;
  final passwordFlag = ref.watch(passwordChangeFlagProvider);
  String? waitingLink;

  String? redirect(Uri uri) {
    final state = session.state.value;
    final link = paymentLinkOf(uri);
    if (state is SessionUnknown) {
      waitingLink = link ?? waitingLink;
    }
    // Liên kết mở lúc chưa khôi phục xong phiên thì đi tiếp khi đã biết là ai.
    final resumed = state is SignedIn && uri.path == Routes.start
        ? waitingLink
        : null;
    if (state is! SessionUnknown) {
      waitingLink = null;
    }
    final target = link ?? resumed;
    return redirectFor(
          state: state,
          mustChangePassword: passwordFlag.value,
          path: target ?? uri.path,
        ) ??
        target;
  }

  final router = GoRouter(
    initialLocation: ref.watch(firstLocationProvider),
    // Không để go_router tự đọc: thay phiên là tạo lại bộ điều hướng, liên kết cũ sẽ bị mở lại cho người sau.
    overridePlatformDefaultLocation: true,
    refreshListenable: Listenable.merge([session.state, passwordFlag]),
    redirect: (_, state) => redirect(state.uri),
    errorBuilder: (_, _) => const _NotFoundScreen(),
    routes: [
      GoRoute(path: Routes.start, builder: (_, _) => const StartScreen()),
      GoRoute(path: Routes.welcome, builder: (_, _) => const WelcomeScreen()),
      GoRoute(path: Routes.login, builder: (_, _) => const LoginScreen()),
      GoRoute(path: Routes.register, builder: (_, _) => const RegisterScreen()),
      GoRoute(
        path: Routes.verifyEmail,
        builder: (_, state) => VerifyEmailScreen(
          args: switch (state.extra) {
            final VerifyEmailArgs args => args,
            // Mở thẳng bằng đường dẫn: màn này sẽ hỏi email.
            _ => const VerifyEmailArgs(),
          },
        ),
      ),
      GoRoute(path: Routes.terms, builder: (_, _) => const TermsScreen()),
      GoRoute(
        path: Routes.useWeb,
        builder: (_, _) => const UseWebScreen(
          description: 'Tài khoản quản trị dùng trên trang web. Mời bạn mở trang web trên máy tính để đăng nhập.',
        ),
      ),
      GoRoute(
        path: Routes.trainerToday,
        builder: (_, _) => const UseWebScreen(
          description: 'Huấn luyện viên hiện làm việc trên trang web. Mời bạn mở Trainer Portal trên máy tính để đăng nhập.',
        ),
      ),
      // Nằm ngoài thanh tab: khi bắt buộc đổi mật khẩu thì không có màn nào phía sau để quay lại.
      GoRoute(
        path: Routes.memberPassword,
        builder: (_, _) => const ChangePasswordScreen(),
      ),
      GoRoute(
        path: Routes.memberFaceEnroll,
        builder: (_, _) => const FaceEnrollScreen(),
      ),
      GoRoute(
        path: Routes.memberBodyNew,
        builder: (_, _) => const BodyMetricFormScreen(),
      ),
      GoRoute(
        path: Routes.memberPackages,
        builder: (_, _) => const PackagesScreen(),
      ),
      GoRoute(
        path: '${Routes.memberPackages}/:id',
        builder: (_, state) => switch (_idOf(state, 'id')) {
          final id? => PackageDetailScreen(packageId: id),
          _ => const _NotFoundScreen(),
        },
      ),
      GoRoute(
        path: Routes.memberExercises,
        builder: (_, _) => const ExercisesScreen(),
      ),
      GoRoute(
        path: '${Routes.memberExercises}/:id',
        builder: (_, state) => switch (_idOf(state, 'id')) {
          final id? => ExerciseDetailScreen(exerciseId: id),
          _ => const _NotFoundScreen(),
        },
      ),
      GoRoute(
        path: '/member/checkout/:membershipId',
        builder: (_, state) => switch (_idOf(state, 'membershipId')) {
          final id? => CheckoutScreen(membershipId: id),
          _ => const _NotFoundScreen(),
        },
      ),
      GoRoute(
        path: '/member/payment/:ref',
        builder: (_, state) => switch (state.pathParameters['ref']) {
          final ref? when isTransactionRef(ref) => PaymentScreen(
            key: ValueKey(ref),
            transactionRef: ref,
          ),
          _ => const _NotFoundScreen(),
        },
      ),
      GoRoute(
        path: Routes.memberTrainingProfile,
        builder: (_, state) => TrainingProfileScreen(
          initialStep: int.tryParse(state.uri.queryParameters['step'] ?? ''),
        ),
      ),
      GoRoute(
        path: Routes.memberPlan,
        builder: (_, _) => const MyPlansScreen(),
      ),
      GoRoute(
        path: Routes.memberPlanSplit,
        builder: (_, _) => const SplitScreen(),
      ),
      GoRoute(
        path: '${Routes.memberPlan}/generating/:id',
        builder: (_, state) => switch (_idOf(state, 'id')) {
          final id? => PlanGeneratingScreen(
            key: ValueKey(id),
            generationId: id,
          ),
          _ => const _NotFoundScreen(),
        },
      ),
      GoRoute(
        path: '${Routes.memberPlan}/:id/preview',
        builder: (_, state) => switch (_idOf(state, 'id')) {
          final id? => PlanPreviewScreen(key: ValueKey(id), planId: id),
          _ => const _NotFoundScreen(),
        },
      ),
      StatefulShellRoute.indexedStack(
        builder: (_, _, shell) => MemberShell(shell: shell),
        branches: [
          _tab(Routes.memberHome, const HomeScreen()),
          _tab(
            Routes.memberSchedule,
            const ComingSoonTab(
              title: 'Lịch tập',
              description: 'Lịch tập trong tuần của bạn sẽ hiện ở đây.',
              actionLabel: 'Kế hoạch của tôi',
              actionRoute: Routes.memberPlan,
            ),
          ),
          _tab(Routes.memberCheckIn, const CheckInTab()),
          _tab(Routes.memberBody, const BodyTab()),
          _tab(Routes.memberAccount, const AccountScreen()),
        ],
      ),
    ],
  );
  ref.onDispose(router.dispose);
  return router;
});

/// `null` khi đường dẫn mở từ bên ngoài không có số.
int? _idOf(GoRouterState state, String name) =>
    int.tryParse(state.pathParameters[name] ?? '');

StatefulShellBranch _tab(String path, Widget screen) => StatefulShellBranch(
  routes: [GoRoute(path: path, builder: (_, _) => screen)],
);

class _NotFoundScreen extends StatelessWidget {
  const _NotFoundScreen();

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: Center(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: EmptyState(
            title: 'Không tìm thấy màn này',
            description: 'Liên kết đã cũ hoặc không đúng.',
            action: AppButton(
              label: 'Về màn đầu',
              onPressed: () => context.go(Routes.start),
            ),
          ),
        ),
      ),
    ),
  );
}
