import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';
import 'last_payment_store.dart';

/// Màn chờ hỏi lại mỗi 3 giây (04, `getMyPayment`); Trang chủ hỏi thưa hơn vì không ai đứng nhìn.
const _waitingInterval = Duration(seconds: 3);
const _homeInterval = Duration(seconds: 10);

/// Mở trang của VNPay, trả `false` khi máy không mở được.
typedef PageOpener = Future<bool> Function(Uri page);

/// Trình duyệt thật chứ không phải khung web trong ứng dụng: ứng dụng ngân hàng và trang quay về cần mở qua lại được.
Future<bool> openInBrowser(Uri page) =>
    launchUrl(page, mode: LaunchMode.externalApplication);

/// Hai provider này được gán khi mở ứng dụng, xem `main.dart`.
final lastPaymentStoreProvider = Provider<LastPaymentStore>(
  (ref) => throw StateError('Chưa gán lastPaymentStoreProvider'),
);
final pageOpenerProvider = Provider<PageOpener>(
  (ref) => throw StateError('Chưa gán pageOpenerProvider'),
);

/// Một giao dịch, tự hỏi lại khi còn chờ kết quả hoặc khi mất mạng giữa chừng.
final paymentProvider = FutureProvider.autoDispose
    .family<PaymentDetail, String>(
      (ref, transactionRef) => _poll(ref, transactionRef, _waitingInterval),
    );

/// Giao dịch gần nhất nếu Trang chủ còn phải nhắc: đang chờ kết quả, hoặc đã nhận tiền mà phải hoàn.
final unfinishedPaymentProvider = FutureProvider.autoDispose<PaymentDetail?>((
  ref,
) async {
  final user = ref.watch(currentUserProvider);
  final store = ref.watch(lastPaymentStoreProvider);
  if (user == null) {
    return null;
  }
  final String? transactionRef;
  try {
    transactionRef = await store.read(user.userId);
  } on Object {
    return null;
  }
  if (transactionRef == null || !ref.mounted) {
    return null;
  }
  final payment = await _poll(ref, transactionRef, _homeInterval);
  return payment.status == PaymentStatus.pending || payment.refundRequired
      ? payment
      : null;
});

Future<PaymentDetail> _poll(
  Ref ref,
  String transactionRef,
  Duration interval,
) async {
  void askAgain() {
    if (ref.mounted) {
      final timer = Timer(interval, ref.invalidateSelf);
      ref.onDispose(timer.cancel);
    }
  }

  try {
    final payment = await ref
        .read(apiClientProvider)
        .getMyPayment(transactionRef);
    if (payment.status == PaymentStatus.pending) {
      askAgain();
    }
    return payment;
  } on ApiException catch (error) {
    // Lỗi 4xx thì hỏi lại cũng vậy.
    if ((error.status ?? 500) >= 500) {
      askAgain();
    }
    rethrow;
  }
}

final paymentActionsProvider = Provider<PaymentActions>(PaymentActions.new);

class PaymentActions {
  PaymentActions(this._ref);

  final Ref _ref;

  /// Tạo giao dịch rồi mở trang VNPay. Trả mã giao dịch, `null` khi không mở được trình duyệt.
  Future<String?> pay(int membershipId) async {
    final store = _ref.read(lastPaymentStoreProvider);
    final open = _ref.read(pageOpenerProvider);
    final userId = _ref.read(currentUserProvider)?.userId;
    final checkout = await _ref
        .read(apiClientProvider)
        .createPayment(membershipId);
    // Đăng xuất trong lúc chờ: không để lại mã của người trước.
    if (userId == null || !_ref.mounted) {
      return null;
    }
    // Lưu trước khi rời ứng dụng: Android có thể đóng ứng dụng trong lúc khách trả tiền.
    await _ignoringErrors(() => store.write(userId, checkout.transactionRef));
    if (await _opened(open, checkout.paymentUrl)) {
      return checkout.transactionRef;
    }
    await _ignoringErrors(store.clear);
    return null;
  }

  static Future<bool> _opened(PageOpener open, String url) async {
    try {
      return await open(Uri.parse(url));
    } on Object {
      return false;
    }
  }

  static Future<void> _ignoringErrors(Future<void> Function() action) async {
    try {
      await action();
    } on Object {
      // Xem LastPaymentStore: không có mã thì chỉ mất dải ở Trang chủ.
    }
  }
}
