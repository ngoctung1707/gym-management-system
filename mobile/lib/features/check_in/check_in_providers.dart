import 'dart:typed_data';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api/api.dart';
import '../../core/session/session_providers.dart';

final faceDataProvider = FutureProvider.autoDispose<FaceDataStatus>(
  (ref) => ref.watch(apiClientProvider).getFaceDataStatus(),
);

final faceEnrollmentProvider = Provider<FaceEnrollment>(FaceEnrollment.new);

class FaceEnrollment {
  FaceEnrollment(this._ref);

  final Ref _ref;

  Future<void> send(List<Uint8List> images) async {
    try {
      await _ref
          .read(apiClientProvider)
          .enrollFace(images, consentAccepted: true);
    } finally {
      // Mất mạng lúc chờ phản hồi thì backend vẫn có thể đã lưu.
      if (_ref.mounted) {
        _ref.invalidate(faceDataProvider);
      }
    }
  }
}
