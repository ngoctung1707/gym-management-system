import 'dart:async';
import 'dart:math';

import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';
import 'registration_rules.dart';

const _resendSeconds = 60;
const _codeErrors = {'OTP_INVALID', 'OTP_EXPIRED', 'OTP_TOO_MANY_ATTEMPTS'};

class VerifyEmailArgs {
  const VerifyEmailArgs({this.email = '', this.codeSent = false, this.sent});

  final String email;

  /// Đã có mã gửi tới [email]. Nếu chưa thì màn này hỏi email và gửi mã trước.
  final bool codeSent;

  /// `null` khi không biết hạn của mã đã gửi.
  final OtpSent? sent;
}

/// MB-03. Mở sau khi đăng ký, hoặc từ màn đăng nhập khi tài khoản chưa xác thực.
class VerifyEmailScreen extends ConsumerStatefulWidget {
  const VerifyEmailScreen({super.key, this.args = const VerifyEmailArgs()});

  final VerifyEmailArgs args;

  @override
  ConsumerState<VerifyEmailScreen> createState() => _VerifyEmailScreenState();
}

class _VerifyEmailScreenState extends ConsumerState<VerifyEmailScreen>
    with FormSubmit {
  late final _email = TextEditingController(text: widget.args.email);
  final _code = TextEditingController();
  late bool _codeSent = widget.args.codeSent;
  late String _maskedEmail = widget.args.sent?.maskedEmail ?? widget.args.email;
  Timer? _timer;
  int _remaining = 0;
  bool _resending = false;

  @override
  final fieldNodes = {'email': FocusNode(), 'code': FocusNode()};

  @override
  void initState() {
    super.initState();
    if (widget.args.sent case final sent?) {
      _countDown(sent);
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    _email.dispose();
    _code.dispose();
    for (final node in fieldNodes.values) {
      node.dispose();
    }
    super.dispose();
  }

  void _countDown(OtpSent sent) {
    // Giới hạn hai đầu: đồng hồ điện thoại sai thì cũng không khóa nút lâu hơn khoảng chờ của backend.
    final total = sent.resendAfter
        .difference(DateTime.now())
        .inMilliseconds
        .clamp(0, _resendSeconds * 1000);
    final seconds = (total / 1000).ceil();
    _timer?.cancel();
    _remaining = seconds;
    _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
      // `tick` tính cả những giây ứng dụng bị treo lúc người dùng sang hộp thư.
      setState(() => _remaining = max(0, seconds - timer.tick));
      if (_remaining == 0) {
        timer.cancel();
      }
    });
  }

  void _received(OtpSent sent) {
    _maskedEmail = sent.maskedEmail;
    _codeSent = true;
    _code.clear();
    _countDown(sent);
  }

  Future<void> _requestCode() => submit(() async {
    final email = normalizeEmail(_email.text);
    if (emailError(email) case final error?) {
      return {'email': error};
    }
    try {
      final sent = await ref.read(apiClientProvider).resendOtp(email);
      if (mounted) {
        setState(() => _received(sent));
      }
    } on ApiException catch (error) {
      if (error.code != 'RATE_LIMITED' || !mounted) {
        rethrow;
      }
      // Vừa gửi mã trước đó: mã ấy vẫn dùng được.
      setState(() {
        _maskedEmail = email;
        _codeSent = true;
      });
    }
    return const {};
  });

  Future<void> _resend() async {
    if (_resending) {
      return;
    }
    setState(() => _resending = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      final sent = await ref
          .read(apiClientProvider)
          .resendOtp(normalizeEmail(_email.text));
      if (!mounted) {
        return;
      }
      setState(() {
        errors = const FormErrors();
        _received(sent);
      });
      showToast(messenger, ToastKind.success, 'Đã gửi mã mới');
    } on ApiException catch (error) {
      if (mounted) {
        showToast(messenger, ToastKind.error, describeError(error));
      }
    } finally {
      if (mounted) {
        setState(() => _resending = false);
      }
    }
  }

  /// Thành công thì phiên mở và bộ điều hướng tự chuyển màn.
  Future<void> _verify() => submit(() async {
    final code = _code.text.trim();
    if (!RegExp(r'^[0-9]{6}$').hasMatch(code)) {
      return {'code': 'Mã gồm 6 chữ số'};
    }
    try {
      await ref
          .read(apiClientProvider)
          .verifyRegistration(email: normalizeEmail(_email.text), code: code);
    } on ApiException catch (error) {
      if (_codeErrors.contains(error.code)) {
        return {'code': describeError(error)};
      }
      rethrow;
    }
    return const {};
  });

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Xác thực email')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 16,
          children: _codeSent ? _codeStep() : _emailStep(),
        ),
      ),
    ),
  );

  List<Widget> _emailStep() => [
    Text(
      'Nhập email bạn đã dùng để đăng ký, chúng tôi sẽ gửi mã xác thực.',
      style: AppText.bodyL.copyWith(color: AppColors.textSecondary),
    ),
    if (errors.message case final message?) FormErrorBox(message),
    AppTextField(
      label: 'Email',
      controller: _email,
      focusNode: fieldNodes['email'],
      error: errors.fields['email'],
      keyboardType: TextInputType.emailAddress,
      textInputAction: TextInputAction.done,
      autofillHints: const [AutofillHints.email],
      onSubmitted: _requestCode,
    ),
    AppButton(label: 'Gửi mã', loading: submitting, onPressed: _requestCode),
  ];

  List<Widget> _codeStep() => [
    Text(
      'Nhập mã 6 số đã gửi tới $_maskedEmail. Không thấy thư thì hãy xem cả hộp thư rác.',
      style: AppText.bodyL.copyWith(color: AppColors.textSecondary),
    ),
    if (errors.message case final message?) FormErrorBox(message),
    AppTextField(
      label: 'Mã xác thực',
      controller: _code,
      focusNode: fieldNodes['code'],
      error: errors.fields['code'],
      keyboardType: TextInputType.number,
      textInputAction: TextInputAction.done,
      autofillHints: const [AutofillHints.oneTimeCode],
      inputFormatters: [
        FilteringTextInputFormatter.digitsOnly,
        LengthLimitingTextInputFormatter(6),
      ],
      style: AppText.metricM,
      onSubmitted: _verify,
    ),
    AppButton(label: 'Xác nhận', loading: submitting, onPressed: _verify),
    AppButton(
      key: const ValueKey('resend'),
      label: _remaining > 0
          ? 'Gửi lại mã sau ${_clock(_remaining)}'
          : 'Gửi lại mã',
      style: AppButtonStyle.ghost,
      loading: _resending,
      onPressed: _remaining > 0 ? null : _resend,
    ),
  ];
}

/// `01:00`, `00:45`.
String _clock(int seconds) =>
    '${'${seconds ~/ 60}'.padLeft(2, '0')}:${'${seconds % 60}'.padLeft(2, '0')}';
