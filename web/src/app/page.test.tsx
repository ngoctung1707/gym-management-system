import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import Page from "@/app/page";

test("trang tạm hiển thị tên hệ thống", () => {
  render(<Page />);

  expect(
    screen.getByRole("heading", { level: 1, name: "Hệ thống quản lý phòng gym" }),
  ).toBeDefined();
});
