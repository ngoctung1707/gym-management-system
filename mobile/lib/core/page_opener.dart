import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';

/// Mở một trang bên ngoài ứng dụng, trả `false` khi máy không mở được.
typedef PageOpener = Future<bool> Function(Uri page);

/// Trình duyệt thật chứ không phải khung web trong ứng dụng: ứng dụng ngân hàng, YouTube và trang quay về từ VNPay cần mở
/// qua lại được.
Future<bool> openInBrowser(Uri page) =>
    launchUrl(page, mode: LaunchMode.externalApplication);

/// Được gán khi mở ứng dụng, xem `main.dart`.
final pageOpenerProvider = Provider<PageOpener>(
  (ref) => throw StateError('Chưa gán pageOpenerProvider'),
);
