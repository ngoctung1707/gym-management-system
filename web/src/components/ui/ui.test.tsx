import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { X } from "lucide-react";
import { afterEach, expect, test, vi } from "vitest";
import { cn } from "@/lib/cn";
import { initialsOf } from "@/components/shell/user-menu";
import { Button } from "./button";
import { Dialog } from "./dialog";
import { IconButton } from "./icon-button";
import { TextField } from "./text-field";

afterEach(cleanup);

test("nút đang xử lý khóa bấm lặp nhưng vẫn giữ tiêu điểm", () => {
  const onClick = vi.fn();
  const { rerender } = render(<Button onClick={onClick}>Lưu</Button>);
  const button = screen.getByRole("button", { name: "Lưu" });
  button.focus();
  fireEvent.click(button);
  rerender(
    <Button onClick={onClick} loading>
      Lưu
    </Button>,
  );
  fireEvent.click(button);
  expect(onClick).toHaveBeenCalledTimes(1);
  expect(document.activeElement).toBe(button);
  expect(button.getAttribute("aria-busy")).toBe("true");
});

test("nút biểu tượng có nhãn và vùng chạm 48 × 48", () => {
  render(<IconButton icon={X} label="Đóng" />);
  expect(screen.getByRole("button", { name: "Đóng" }).className).toContain("size-12");
});

test("ô nhập nối nhãn và câu lỗi cho trình đọc màn hình", () => {
  render(<TextField label="Họ tên" helper="Gợi ý" error="Bắt buộc" />);
  const input = screen.getByLabelText("Họ tên");
  expect(input.getAttribute("aria-invalid")).toBe("true");
  expect(document.getElementById(input.getAttribute("aria-describedby")!)?.textContent).toBe("Bắt buộc");
  expect(screen.queryByText("Gợi ý")).toBeNull();
});

test("hộp thoại có tên, đóng được bằng Esc", () => {
  const onOpenChange = vi.fn();
  render(
    <Dialog open onOpenChange={onOpenChange} title="Hủy lịch hẹn?" actions={<Button>Giữ lịch</Button>} />,
  );
  fireEvent.keyDown(screen.getByRole("dialog", { name: "Hủy lịch hẹn?" }), { key: "Escape" });
  expect(onOpenChange).toHaveBeenCalledWith(false);
});

test("class sau thay class trước, kiểu chữ không lẫn với màu chữ", () => {
  expect(cn("type-body-m text-text-primary p-2", "type-web-h1 p-4")).toBe("text-text-primary type-web-h1 p-4");
});

test.each([
  ["Nguyễn Thu Hà", "TH"],
  ["Quản trị viên", "TV"],
  ["  đạt ", "Đ"],
])("chữ viết tắt của %j", (name, initials) => {
  expect(initialsOf(name)).toBe(initials);
});
