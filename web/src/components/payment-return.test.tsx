import { cleanup, render, screen } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { appLink } from "@/lib/payment-return";
import { PaymentReturn } from "./payment-return";

beforeEach(cleanup);

test("chỉ ghép mã đúng dạng vào liên kết của ứng dụng", () => {
  expect(appLink("GD300304ABCDEFGH23")).toBe("gym://payment/GD300304ABCDEFGH23");
  for (const bad of [undefined, "", "a b", "../x", "GD1?x=1", "GD1#", "a".repeat(41), ["GD1", "GD2"]]) {
    expect(appLink(bad)).toBeNull();
  }
});

test("tự mở ứng dụng một lần, còn nút khi bị trình duyệt chặn, không nói kết quả", () => {
  const open = vi.fn();
  const view = render(<PaymentReturn link="gym://payment/GD-1" open={open} />);
  view.rerender(<PaymentReturn link="gym://payment/GD-1" open={open} />);

  expect(open.mock.calls).toEqual([["gym://payment/GD-1"]]);
  expect(screen.getByRole("link", { name: "Mở ứng dụng" }).getAttribute("href")).toBe("gym://payment/GD-1");
  expect(document.body.textContent).not.toMatch(/thành công|thất bại/i);
});

test("mã sai dạng thì không mở gì, chỉ cách tự mở ứng dụng", () => {
  const open = vi.fn();
  render(<PaymentReturn link={null} open={open} />);

  expect(open).not.toHaveBeenCalled();
  expect(screen.queryByRole("link", { name: "Mở ứng dụng" })).toBeNull();
  expect(screen.getByText(/Hãy mở ứng dụng trên điện thoại/)).toBeDefined();
});
