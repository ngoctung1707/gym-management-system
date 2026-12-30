import 'dart:io';
import 'dart:typed_data';

import 'package:camera/camera.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

/// Người dùng không cho ứng dụng dùng camera.
class CameraDenied implements Exception {
  const CameraDenied();
}

/// Camera trước của điện thoại. Kiểm thử thay bằng bản giả.
abstract interface class FaceCamera {
  /// Hỏi quyền nếu chưa có. Ném [CameraDenied] khi bị từ chối.
  Future<void> open();

  Widget preview();

  /// Ảnh JPEG, chỉ còn trong bộ nhớ khi hàm này trả về.
  Future<Uint8List> capture();

  Future<void> close();
}

/// Được gán khi mở ứng dụng, xem `main.dart`.
final faceCameraProvider = Provider<FaceCamera Function()>(
  (ref) => throw StateError('Chưa gán faceCameraProvider'),
);

class DeviceFaceCamera implements FaceCamera {
  CameraController? _controller;

  @override
  Future<void> open() async {
    try {
      final cameras = await availableCameras();
      if (cameras.isEmpty) {
        throw StateError('Máy không có camera');
      }
      final controller = CameraController(
        cameras.firstWhere(
          (camera) => camera.lensDirection == CameraLensDirection.front,
          orElse: () => cameras.first,
        ),
        // 720p: đủ rõ cho Face Service, ba ảnh vẫn nhẹ khi gửi bằng mạng di động.
        ResolutionPreset.high,
        enableAudio: false,
      );
      _controller = controller;
      await controller.initialize();
    } on CameraException catch (error) {
      await close();
      if (error.code.startsWith('CameraAccess')) {
        throw const CameraDenied();
      }
      rethrow;
    }
  }

  @override
  Widget preview() => CameraPreview(_controller!);

  @override
  Future<Uint8List> capture() async =>
      readAndDelete(File((await _controller!.takePicture()).path));

  @override
  Future<void> close() async {
    final controller = _controller;
    _controller = null;
    await controller?.dispose();
  }
}

/// Thư viện camera luôn ghi ảnh ra bộ nhớ đệm của ứng dụng. Đọc xong thì xóa ngay, đọc lỗi cũng xóa. Ứng dụng bị tắt
/// đúng giữa hai bước này thì `MainActivity` dọn ở lần mở sau.
Future<Uint8List> readAndDelete(File file) async {
  try {
    return await file.readAsBytes();
  } finally {
    await file.delete();
  }
}
