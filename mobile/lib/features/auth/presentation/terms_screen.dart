import 'package:material_ui/material_ui.dart';

import '../../../core/brand.dart';
import '../../../core/theme/app_tokens.dart';

/// Bản tóm tắt của đồ án. Đổi cách thu hoặc gửi dữ liệu thì phải sửa cả ở đây.
const _sections = [
  (
    'Về ứng dụng',
    '$brandName là đồ án tốt nghiệp về quản lý phòng gym. Kế hoạch tập, dinh dưỡng và đánh giá thể trạng trong ứng dụng '
        'chỉ để tham khảo, không thay cho tư vấn y tế. Nếu bạn có bệnh, chấn thương hoặc đang mang thai, hãy hỏi bác sĩ '
        'trước khi tập.',
  ),
  (
    'Khi dùng ứng dụng',
    'Bạn cần đủ 18 tuổi, khai thông tin đúng và giữ kín mật khẩu. Hội viên 16–17 tuổi vui lòng đăng ký tại quầy.',
  ),
  (
    'Dữ liệu được lưu',
    'Họ tên, email, số điện thoại, giới tính, ngày sinh; gói tập, thanh toán, lịch sử check-in; hồ sơ tập, chỉ số cơ '
        'thể và kết quả tập mà bạn nhập. Dữ liệu này dùng để quản lý gói tập và gợi ý kế hoạch cho bạn. Quản trị viên '
        'phòng gym và huấn luyện viên phụ trách bạn xem được phần cần cho công việc của họ.',
  ),
  (
    'Khuôn mặt',
    'Dữ liệu khuôn mặt chỉ được thu khi bạn đồng ý riêng ở bước đăng ký khuôn mặt. Bạn có thể yêu cầu xóa bất cứ lúc '
        'nào tại quầy. Hệ thống lưu dãy số đặc trưng để nhận ra bạn lúc check-in, không lưu ảnh.',
  ),
  (
    'Dịch vụ bên ngoài',
    'Để gợi ý kế hoạch, hệ thống gửi dữ liệu không định danh cho một dịch vụ AI bên ngoài: mục tiêu, trình độ, thời '
        'lượng buổi tập, nhóm cơ muốn cải thiện và danh sách bài tập. Hệ thống không gửi họ tên, số điện thoại, mã hội '
        'viên, chỉ số cơ thể hay thông tin chấn thương của bạn. Nhà cung cấp AI có thể dùng dữ liệu không định danh này '
        'để cải thiện dịch vụ của họ. Thanh toán trực tuyến đi qua VNPay; thư gửi tới bạn đi qua nhà cung cấp email.',
  ),
  (
    'Cần hỗ trợ',
    'Nếu muốn sửa thông tin hoặc có thắc mắc về dữ liệu của mình, bạn vui lòng liên hệ quầy.',
  ),
];

class TermsScreen extends StatelessWidget {
  const TermsScreen({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Điều khoản')),
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 8,
          children: [
            Text(
              'Điều khoản sử dụng và Chính sách quyền riêng tư, bản tóm tắt.',
              style: AppText.bodyM.copyWith(color: AppColors.textSecondary),
            ),
            for (final (title, text) in _sections) ...[
              const SizedBox(height: 8),
              Semantics(
                header: true,
                child: Text(title, style: AppText.mobileH3),
              ),
              Text(text, style: AppText.bodyL),
            ],
          ],
        ),
      ),
    ),
  );
}
