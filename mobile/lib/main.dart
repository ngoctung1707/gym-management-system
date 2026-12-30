import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'core/api/api.dart';
import 'core/page_opener.dart';
import 'core/brand.dart';
import 'core/router/app_router.dart';
import 'core/router/redirect.dart';
import 'core/session/session_providers.dart';
import 'core/theme/app_theme.dart';
import 'features/check_in/face_camera.dart';
import 'features/payment/last_payment_store.dart';
import 'features/payment/payment_providers.dart';

void main() {
  runApp(
    GymApp(
      client: ApiClient(
        baseUrl: apiBaseUrlFromEnvironment(),
        store: const SecureRefreshTokenStore(),
      ),
    ),
  );
}

/// Đăng xuất hoặc đổi tài khoản thì thay cả [ProviderScope] và mọi màn bên trong: dữ liệu đã tải, chữ đang nhập và lịch
/// sử điều hướng của người trước đều mất.
class GymApp extends StatefulWidget {
  const GymApp({
    super.key,
    required this.client,
    this.lastPayment = const SecureLastPaymentStore(),
    this.openPage = openInBrowser,
    this.faceCamera = DeviceFaceCamera.new,
  });

  final ApiClient client;
  final LastPaymentStore lastPayment;
  final PageOpener openPage;
  final FaceCamera Function() faceCamera;

  @override
  State<GymApp> createState() => _GymAppState();
}

class _GymAppState extends State<GymApp> {
  late int _generation = _session.credential.generation;

  /// Chỉ phiên đầu tiên được mở bằng liên kết của hệ điều hành.
  String _firstLocation =
      WidgetsBinding.instance.platformDispatcher.defaultRouteName;

  Session get _session => widget.client.session;

  @override
  void initState() {
    super.initState();
    _session.state.addListener(_onSession);
  }

  @override
  void dispose() {
    _session.state.removeListener(_onSession);
    super.dispose();
  }

  void _onSession() {
    final generation = _session.credential.generation;
    if (generation == _generation) {
      return;
    }
    // Ảnh đã giải mã nằm ngoài ProviderScope.
    PaintingBinding.instance.imageCache
      ..clear()
      ..clearLiveImages();
    if (_session.state.value is SignedOut) {
      unawaited(_forgetPayment());
    }
    setState(() {
      _generation = generation;
      _firstLocation = Routes.start;
    });
  }

  Future<void> _forgetPayment() async {
    try {
      await widget.lastPayment.clear();
    } on Object {
      // Mã gắn với tài khoản nên người đăng nhập sau cũng không đọc được.
    }
  }

  @override
  Widget build(BuildContext context) => ProviderScope(
    key: ValueKey(_generation),
    // Lỗi thì hiện nút Thử lại, không âm thầm gọi lại nhiều lần.
    retry: (_, _) => null,
    overrides: [
      apiClientProvider.overrideWithValue(widget.client),
      lastPaymentStoreProvider.overrideWithValue(widget.lastPayment),
      pageOpenerProvider.overrideWithValue(widget.openPage),
      firstLocationProvider.overrideWithValue(_firstLocation),
      faceCameraProvider.overrideWithValue(widget.faceCamera),
    ],
    child: const _App(),
  );
}

class _App extends ConsumerWidget {
  const _App();

  @override
  Widget build(BuildContext context, WidgetRef ref) => MaterialApp.router(
    title: brandName,
    theme: appTheme,
    themeMode: ThemeMode.light,
    // Luôn là tiếng Việt, kể cả khi điện thoại đặt ngôn ngữ khác. Phải lấy `GlobalMaterialLocalizations` của material_ui:
    // lớp cùng tên trong flutter_localizations dành cho Material cũ, thành phần ở đây không đọc được.
    locale: const Locale('vi'),
    supportedLocales: const [Locale('vi')],
    localizationsDelegates: GlobalMaterialLocalizations.delegates,
    routerConfig: ref.watch(routerProvider),
  );
}
