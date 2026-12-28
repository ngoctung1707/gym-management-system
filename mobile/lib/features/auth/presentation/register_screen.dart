import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/router/redirect.dart';
import '../../../core/session/session_providers.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_text_field.dart';
import '../../../core/widgets/date_field.dart';
import '../../../core/widgets/form_error.dart';
import '../../../core/widgets/form_submit.dart';
import '../../../core/widgets/labeled_field.dart';
import '../../account/presentation/password_rules.dart';
import 'registration_rules.dart';
import 'verify_email_screen.dart';

/// Lỗi nghiệp vụ thuộc về một ô.
const _fieldOfCode = {
  'EMAIL_TAKEN': 'email',
  'PHONE_TAKEN': 'phone',
  'UNDER_AGE_APP': 'dateOfBirth',
};

/// MB-02.
class RegisterScreen extends ConsumerStatefulWidget {
  const RegisterScreen({super.key});

  @override
  ConsumerState<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends ConsumerState<RegisterScreen>
    with FormSubmit {
  final _fullName = TextEditingController();
  final _email = TextEditingController();
  final _phone = TextEditingController();
  final _password = TextEditingController();
  Gender? _gender;
  DateTime? _born;
  bool _accepted = false;

  /// Email vừa được gửi mã: lần đăng ký trước có thể đã thành công mà ứng dụng không nhận được phản hồi.
  String? _codeSentTo;

  @override
  final fieldNodes = {
    'fullName': FocusNode(),
    'email': FocusNode(),
    'phone': FocusNode(),
    'password': FocusNode(),
    'gender': FocusNode(),
    'dateOfBirth': FocusNode(),
    'acceptTerms': FocusNode(),
  };

  @override
  void dispose() {
    for (final controller in [_fullName, _email, _phone, _password]) {
      controller.dispose();
    }
    for (final node in fieldNodes.values) {
      node.dispose();
    }
    super.dispose();
  }

  Future<void> _register() => submit(() async {
    _codeSentTo = null;
    final fullName = _fullName.text.trim();
    final email = normalizeEmail(_email.text);
    final phone = normalizePhone(_phone.text);
    final gender = _gender;
    final born = _born;
    final invalid = {
      if (fullName.isEmpty) 'fullName': 'Hãy nhập họ và tên',
      if (fullName.length > 120) 'fullName': 'Họ và tên tối đa 120 ký tự',
      'email': ?emailError(email),
      'phone': ?phoneError(phone),
      'password': ?passwordError(_password.text),
      if (gender == null) 'gender': 'Hãy chọn giới tính',
      if (born == null)
        'dateOfBirth': 'Hãy chọn ngày sinh'
      else if (!isAdult(born, DateTime.now()))
        'dateOfBirth': describeCode('UNDER_AGE_APP'),
      if (!_accepted) 'acceptTerms': 'Bạn cần đồng ý để tạo tài khoản',
    };
    if (invalid.isNotEmpty) {
      return invalid;
    }
    final router = GoRouter.of(context);
    final OtpSent sent;
    try {
      sent = await ref
          .read(apiClientProvider)
          .registerMember(
            RegisterRequest(
              fullName: fullName,
              email: email,
              phone: phone,
              password: _password.text,
              gender: gender!,
              dateOfBirth: _isoDate(born!),
              acceptTerms: _accepted,
            ),
          );
    } on ApiException catch (error) {
      if (_fieldOfCode[error.code] case final field?) {
        return {field: describeError(error)};
      }
      if (error.code == 'RATE_LIMITED') {
        _codeSentTo = email;
      }
      rethrow;
    }
    router.push(
      Routes.verifyEmail,
      extra: VerifyEmailArgs(email: email, codeSent: true, sent: sent),
    );
    return const {};
  });

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Tạo tài khoản')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
        child: AutofillGroup(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            spacing: 16,
            children: [
              AppTextField(
                label: 'Họ và tên',
                controller: _fullName,
                focusNode: fieldNodes['fullName'],
                error: errors.fields['fullName'],
                keyboardType: TextInputType.name,
                textCapitalization: TextCapitalization.words,
                autofillHints: const [AutofillHints.name],
              ),
              AppTextField(
                label: 'Email',
                controller: _email,
                focusNode: fieldNodes['email'],
                helper: 'Mã xác thực được gửi tới email này',
                error: errors.fields['email'],
                keyboardType: TextInputType.emailAddress,
                autofillHints: const [AutofillHints.email],
              ),
              AppTextField(
                label: 'Số điện thoại',
                controller: _phone,
                focusNode: fieldNodes['phone'],
                error: errors.fields['phone'],
                keyboardType: TextInputType.phone,
                autofillHints: const [AutofillHints.telephoneNumber],
              ),
              AppTextField(
                label: 'Mật khẩu',
                controller: _password,
                focusNode: fieldNodes['password'],
                helper: passwordHint,
                error: errors.fields['password'],
                obscure: true,
                textInputAction: TextInputAction.done,
                autofillHints: const [AutofillHints.newPassword],
              ),
              LabeledField(
                label: 'Giới tính',
                error: errors.fields['gender'],
                child: RadioGroup<Gender>(
                  groupValue: _gender,
                  onChanged: (value) => setState(() => _gender = value),
                  child: Column(
                    children: [
                      for (final (gender, label) in const [
                        (Gender.female, 'Nữ'),
                        (Gender.male, 'Nam'),
                      ])
                        RadioListTile(
                          value: gender,
                          title: Text(label, style: AppText.bodyL),
                          contentPadding: EdgeInsets.zero,
                          focusNode: gender == Gender.female
                              ? fieldNodes['gender']
                              : null,
                        ),
                    ],
                  ),
                ),
              ),
              DateField(
                label: 'Ngày sinh',
                value: _born,
                firstDate: DateTime(1900),
                lastDate: DateTime.now(),
                focusNode: fieldNodes['dateOfBirth'],
                error: errors.fields['dateOfBirth'],
                onChanged: (date) => setState(() => _born = date),
              ),
              LabeledField(
                error: errors.fields['acceptTerms'],
                child: CheckboxListTile(
                  value: _accepted,
                  onChanged: (value) =>
                      setState(() => _accepted = value ?? false),
                  focusNode: fieldNodes['acceptTerms'],
                  controlAffinity: ListTileControlAffinity.leading,
                  contentPadding: EdgeInsets.zero,
                  title: const Text(
                    'Tôi đồng ý với Điều khoản và Chính sách quyền riêng tư',
                    style: AppText.bodyM,
                  ),
                ),
              ),
              AppButton(
                label: 'Đọc Điều khoản và Chính sách quyền riêng tư',
                style: AppButtonStyle.ghost,
                onPressed: () => context.push(Routes.terms),
              ),
              // Đặt cạnh nút gửi: form dài, lỗi ở đầu form sẽ nằm ngoài màn hình.
              if (_codeSentTo case final email?) ...[
                const FormErrorBox(
                  'Mã xác thực đã được gửi tới email này. Bạn có thể nhập mã đó, hoặc đợi ít phút rồi đăng ký lại nếu '
                  'muốn sửa thông tin.',
                ),
                AppButton(
                  label: 'Nhập mã đã gửi',
                  style: AppButtonStyle.secondary,
                  onPressed: () => context.push(
                    Routes.verifyEmail,
                    extra: VerifyEmailArgs(email: email, codeSent: true),
                  ),
                ),
              ] else if (errors.message case final message?)
                FormErrorBox(message),
              AppButton(
                label: 'Tiếp tục',
                loading: submitting,
                onPressed: _register,
              ),
              AppButton(
                label: 'Đã có tài khoản? Đăng nhập',
                style: AppButtonStyle.ghost,
                onPressed: () => context.pushReplacement(Routes.login),
              ),
            ],
          ),
        ),
      ),
    ),
  );
}

String _isoDate(DateTime date) =>
    '${'${date.year}'.padLeft(4, '0')}-${'${date.month}'.padLeft(2, '0')}-${'${date.day}'.padLeft(2, '0')}';
