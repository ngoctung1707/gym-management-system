import { readFileSync } from "node:fs";
import { join } from "node:path";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { X } from "lucide-react";
import { compile } from "tailwindcss";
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

const tokens = readFileSync(join(import.meta.dirname, "../../app/tokens.css"), "utf8");

/** Các class `hover:`, `active:` có hiệu lực với phần tử khi đang rê chuột hoặc nhấn, tính từ CSS do Tailwind sinh ra. */
async function interactiveStyles(element: Element) {
  const applied: string[] = [];
  for (const name of [...element.classList].filter((name) => /(^|:)(hover|active):/.test(name))) {
    const css = (await compile(`${tokens}\n@tailwind utilities;`)).build([name]);
    const selector = /^\s*(\..+:(?:hover|active)) \{$/m.exec(css)?.[1];
    if (!selector) throw new Error(`Không đọc được CSS của ${name}`);
    if (element.matches(selector.replace(/:(hover|active)$/, ""))) {
      applied.push(name);
    }
  }
  return applied;
}

test.each(["primary", "secondary", "ghost", "danger"] as const)(
  "nút %s bị khóa không đổi màu khi rê chuột, nhấn; nút thường và liên kết thì có",
  async (variant) => {
    render(
      <>
        <Button variant={variant}>Nút</Button>
        <Button variant={variant} disabled>
          Nút khóa
        </Button>
        <Button variant={variant} loading>
          Nút chờ
        </Button>
        <Button variant={variant} asChild>
          <a href="#a">Liên kết</a>
        </Button>
        <Button variant={variant} asChild disabled>
          <a href="#b">Liên kết khóa</a>
        </Button>
      </>,
    );
    const styles = (role: string, name: string) => interactiveStyles(screen.getByRole(role, { name }));
    expect(await styles("button", "Nút")).not.toEqual([]);
    expect(await styles("link", "Liên kết")).toEqual(await styles("button", "Nút"));
    expect(await styles("button", "Nút khóa")).toEqual([]);
    expect(await styles("button", "Đang xử lý…")).toEqual([]);
    expect(await styles("link", "Liên kết khóa")).toEqual([]);
  },
);

test("liên kết kiểu nút bị khóa thì không mở được", () => {
  const onClick = vi.fn();
  render(
    <Button asChild disabled onClick={onClick}>
      <a href="#b">Xem</a>
    </Button>,
  );
  const link = screen.getByRole("link", { name: "Xem" });
  expect(link.getAttribute("aria-disabled")).toBe("true");
  expect(link.hasAttribute("disabled")).toBe(false);
  expect(fireEvent.click(link)).toBe(false);
  expect(onClick).not.toHaveBeenCalled();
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

test("viền ô nhập dùng màu đủ tương phản, ô bị khóa thì không cần", () => {
  render(<TextField label="Họ tên" />);
  const { classList } = screen.getByLabelText("Họ tên");
  expect([...classList].filter((name) => /^(disabled:)?border-border-/.test(name))).toEqual([
    "border-border-input",
    "disabled:border-border-default",
  ]);
});
