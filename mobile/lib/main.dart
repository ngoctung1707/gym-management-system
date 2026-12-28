import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'core/api/api.dart';
import 'core/brand.dart';
import 'core/router/app_router.dart';
import 'core/session/session_providers.dart';
import 'core/theme/app_theme.dart';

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
  const GymApp({super.key, required this.client});

  final ApiClient client;

  @override
  State<GymApp> createState() => _GymAppState();
}

class _GymAppState extends State<GymApp> {
  late int _generation = _session.credential.generation;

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
    setState(() => _generation = generation);
  }

  @override
  Widget build(BuildContext context) => ProviderScope(
    key: ValueKey(_generation),
    // Lỗi thì hiện nút Thử lại, không âm thầm gọi lại nhiều lần.
    retry: (_, _) => null,
    overrides: [apiClientProvider.overrideWithValue(widget.client)],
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
