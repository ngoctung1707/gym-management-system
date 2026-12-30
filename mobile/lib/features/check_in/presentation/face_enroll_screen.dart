import 'dart:typed_data';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../../core/api/api.dart';
import '../../../core/theme/app_tokens.dart';
import '../../../core/widgets/app_button.dart';
import '../../../core/widgets/app_toast.dart';
import '../../../core/widgets/form_error.dart';
import '../check_in_providers.dart';
import '../face_camera.dart';

/// Đổi câu này thì phải tăng `CONSENT_VERSION` trong `FaceEnrollmentService` của backend.
const consentText =
    'Tôi đồng ý cho phòng tập lưu dữ liệu đặc trưng khuôn mặt của tôi để nhận ra tôi khi check-in. Hệ thống không lưu '
    'ảnh. Tôi có thể yêu cầu xóa bất cứ lúc nào tại quầy.';

/// Hướng dẫn của từng ảnh. Chỉ xoay nhẹ: xoay nhiều thì các ảnh bị coi là khác người.
const _poses = [
  'Nhìn thẳng vào camera',
  'Quay mặt nhẹ sang trái',
  'Quay mặt nhẹ sang phải',
];

enum _Eye { closed, opening, ready, failed }

/// MB-24. Ảnh chỉ ở trong bộ nhớ của màn này.
class FaceEnrollScreen extends ConsumerStatefulWidget {
  const FaceEnrollScreen({super.key});

  @override
  ConsumerState<FaceEnrollScreen> createState() => _FaceEnrollScreenState();
}

class _FaceEnrollScreenState extends ConsumerState<FaceEnrollScreen> {
  late final FaceCamera _camera;
  late final AppLifecycleListener _lifecycle;
  final _images = <Uint8List>[];

  bool _accepted = false;

  /// Đã qua bước đồng ý. Trước đó không mở camera.
  bool _agreed = false;
  _Eye _eye = _Eye.closed;
  bool _capturing = false;
  bool _sending = false;
  String? _error;

  /// Việc mở, đóng camera nối đuôi nhau: rời ứng dụng rồi quay lại ngay thì không mở khi còn đang đóng.
  Future<void> _cameraWork = Future.value();

  @override
  void initState() {
    super.initState();
    _camera = ref.read(faceCameraProvider)();
    // Nhường camera cho ứng dụng khác khi ứng dụng này ở phía sau. Quay lại từ Cài đặt thì quyền có thể vừa được cấp.
    _lifecycle = AppLifecycleListener(
      onHide: () {
        if (_eye == _Eye.ready) {
          setState(() => _eye = _Eye.closed);
          _queue(_camera.close);
        }
      },
      onShow: () {
        if (_agreed && (_eye == _Eye.closed || _eye == _Eye.failed)) {
          _openCamera();
        }
      },
    );
  }

  @override
  void dispose() {
    _lifecycle.dispose();
    _queue(_camera.close);
    super.dispose();
  }

  void _queue(Future<void> Function() work) {
    _cameraWork = _cameraWork.then((_) => work()).catchError((Object _) {});
  }

  void _agree() {
    if (!_accepted) {
      setState(() => _error = describeCode('CONSENT_REQUIRED'));
      return;
    }
    _agreed = true;
    _openCamera();
  }

  void _openCamera() {
    setState(() {
      _eye = _Eye.opening;
      _error = null;
    });
    _queue(() async {
      if (!mounted) {
        return;
      }
      String? problem;
      try {
        await _camera.open();
      } on CameraDenied {
        problem =
            'Ứng dụng chưa được dùng camera. Hãy mở Cài đặt của điện thoại, cho phép ứng dụng này dùng Máy ảnh rồi '
            'quay lại đây.';
      } on Object {
        problem = 'Chưa mở được camera. Hãy đóng ứng dụng khác đang dùng camera rồi thử lại.';
      }
      if (mounted) {
        setState(() {
          _eye = problem == null ? _Eye.ready : _Eye.failed;
          _error = problem;
        });
      }
    });
  }

  Future<void> _capture() async {
    if (_capturing) {
      return;
    }
    setState(() {
      _capturing = true;
      _error = null;
    });
    String? problem;
    try {
      _images.add(await _camera.capture());
    } on Object {
      problem = 'Chưa chụp được, bạn hãy thử lại.';
    }
    if (!mounted) {
      return;
    }
    setState(() {
      _capturing = false;
      _error = problem;
    });
    if (_images.length == _poses.length) {
      await _send();
    }
  }

  Future<void> _send() async {
    setState(() {
      _sending = true;
      _error = null;
    });
    final messenger = ScaffoldMessenger.of(context);
    Object? failure;
    try {
      await ref.read(faceEnrollmentProvider).send(_images);
    } on Object catch (error) {
      failure = error;
    }
    if (failure == null) {
      showToast(messenger, ToastKind.success, 'Đã đăng ký khuôn mặt');
    }
    if (!mounted) {
      return;
    }
    if (failure == null) {
      context.pop();
      return;
    }
    setState(() {
      _sending = false;
      _error = _describe(failure!);
      // Mất mạng hay hệ thống bận thì ảnh không có lỗi, giữ lại để gửi tiếp.
      final status = failure is ApiException ? failure.status : null;
      if (status != null && status < 500) {
        _images.clear();
      }
    });
  }

  String _describe(Object error) {
    if (error is ApiException) {
      switch (error.code) {
        case 'FACE_NOT_DETECTED':
          return switch (error.meta['faceCount']) {
            final int count when count > 1 => 'Có nhiều hơn một người trong ảnh. Hãy chụp khi chỉ có một mình bạn.',
            _ =>
              'Không thấy khuôn mặt trong ảnh. Hãy đưa cả khuôn mặt vào khung.',
          };
        case 'FACE_SERVICE_UNAVAILABLE':
          // Câu chung của mã này nói về check-in ở Kiosk.
          return 'Chưa xử lý được ảnh do hệ thống nhận diện tạm gián đoạn. Bạn hãy thử lại sau ít phút.';
      }
    }
    return describeError(error);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Đăng ký khuôn mặt')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 16,
          children: [
            ..._agreed ? _photoStep() : _consentStep(),
            AppButton(
              label: 'Để sau',
              style: AppButtonStyle.ghost,
              onPressed: _sending ? null : () => context.pop(),
            ),
          ],
        ),
      ),
    ),
  );

  List<Widget> _consentStep() => [
    const Text(
      'Bạn chụp ba ảnh khuôn mặt để Kiosk nhận ra bạn khi check-in. Việc này không bắt buộc.',
      style: AppText.bodyL,
    ),
    CheckboxListTile(
      value: _accepted,
      onChanged: (value) => setState(() {
        _accepted = value ?? false;
        _error = null;
      }),
      controlAffinity: ListTileControlAffinity.leading,
      contentPadding: EdgeInsets.zero,
      title: const Text(consentText, style: AppText.bodyM),
    ),
    if (_error case final error?) FormErrorBox(error),
    AppButton(label: 'Tiếp tục', onPressed: _agree),
  ];

  List<Widget> _photoStep() {
    final enough = _images.length == _poses.length;
    return [
      Semantics(
        liveRegion: true,
        child: Text(
          enough
              ? 'Đã chụp đủ ba ảnh'
              : 'Ảnh ${_images.length + 1}/${_poses.length}: ${_poses[_images.length]}',
          style: AppText.mobileH3,
          textAlign: TextAlign.center,
        ),
      ),
      _Viewfinder(
        child: switch (_eye) {
          _Eye.ready => _camera.preview(),
          _Eye.failed => const Icon(
            Icons.no_photography_outlined,
            color: AppColors.iconInverse,
            size: 48,
          ),
          _ => null,
        },
      ),
      if (_error case final error?) FormErrorBox(error),
      if (_eye == _Eye.failed && !enough)
        AppButton(label: 'Thử lại', onPressed: _openCamera)
      else if (enough) ...[
        AppButton(
          label: _error == null ? 'Gửi' : 'Gửi lại',
          loading: _sending,
          onPressed: _send,
        ),
        if (!_sending)
          AppButton(
            label: 'Chụp lại từ đầu',
            style: AppButtonStyle.secondary,
            onPressed: () => setState(() {
              _images.clear();
              _error = null;
            }),
          ),
      ] else ...[
        Text(
          'Đứng nơi đủ sáng, bỏ khẩu trang và kính râm, chỉ một mình bạn trong khung.',
          style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
          textAlign: TextAlign.center,
        ),
        AppButton(
          label: 'Chụp',
          loading: _capturing,
          onPressed: _eye == _Eye.ready ? _capture : null,
        ),
      ],
    ];
  }
}

class _Viewfinder extends StatelessWidget {
  const _Viewfinder({required this.child});

  final Widget? child;

  @override
  Widget build(BuildContext context) => ClipRRect(
    borderRadius: const BorderRadius.all(AppRadius.lg),
    child: AspectRatio(
      aspectRatio: 3 / 4,
      child: Stack(
        fit: StackFit.expand,
        children: [
          ColoredBox(
            color: AppColors.bgStructure,
            child: child is Icon || child == null
                ? child
                // Hình camera hẹp và cao hơn khung: phủ kín, cắt bớt trên dưới.
                : FittedBox(
                    fit: BoxFit.cover,
                    child: SizedBox(width: 300, child: child),
                  ),
          ),
          FractionallySizedBox(
            widthFactor: 0.7,
            heightFactor: 0.75,
            child: DecoratedBox(
              decoration: ShapeDecoration(
                shape: OvalBorder(
                  side: BorderSide(color: AppColors.iconInverse, width: 3),
                ),
              ),
            ),
          ),
        ],
      ),
    ),
  );
}
