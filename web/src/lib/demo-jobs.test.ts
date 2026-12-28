import { expect, test } from "vitest";
import { businessDateError, demoJobs } from "./demo-jobs";

const job = (name: string) => demoJobs.find((candidate) => candidate.name === name)!;

test("đủ sáu tác vụ của docs/04-api.yaml, mỗi tên một lần", () => {
  expect(demoJobs.map(({ name }) => name).sort()).toEqual([
    "appointmentTick",
    "closeDay",
    "expirePendingPayments",
    "membershipRollover",
    "reconcilePayments",
    "weeklyCycle",
  ]);
});

test("chỉ các tác vụ backend đã hiện thực mới bấm được", () => {
  expect(demoJobs.filter(({ available }) => available).map(({ name }) => name)).toEqual([
    "membershipRollover",
    "expirePendingPayments",
    "reconcilePayments",
  ]);
});

test.each(["", "2026-12", "1999-12-31", "2101-01-01"])("ngày %j không dùng được", (date) => {
  expect(businessDateError(job("closeDay"), date)).toMatch(/năm từ 2000 đến 2100/);
});

test("tác vụ tuần chỉ nhận thứ Hai, tác vụ khác nhận mọi ngày", () => {
  expect(businessDateError(job("weeklyCycle"), "2026-12-28")).toBeNull();
  expect(businessDateError(job("weeklyCycle"), "2026-12-29")).toMatch(/thứ Hai/);
  expect(businessDateError(job("closeDay"), "2026-12-29")).toBeNull();
  expect(businessDateError(job("closeDay"), "2000-01-01")).toBeNull();
  expect(businessDateError(job("closeDay"), "2100-12-31")).toBeNull();
});
