/// Một trang của danh sách dài. `04-api.yaml` khai báo mẫu này ngay trong response nên bộ sinh mã không tạo ra lớp.
///
/// Trùng tên với `Page` của Flutter: tệp cần cả hai thì `import` một bên với `hide Page`.
class Page<T> {
  const Page({
    required this.items,
    required this.page,
    required this.size,
    required this.totalItems,
    required this.totalPages,
  });

  final List<T> items;

  /// Tính từ 0.
  final int page;
  final int size;
  final int totalItems;
  final int totalPages;
}
