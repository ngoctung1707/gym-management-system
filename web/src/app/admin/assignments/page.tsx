import { AssignmentsScreen } from "@/components/assignments-screen";

/** `?trainer=<id>` mở thẳng danh sách học viên của một PT. */
export default async function AssignmentsPage({ searchParams }: PageProps<"/admin/assignments">) {
  const id = Number((await searchParams).trainer);
  return <AssignmentsScreen trainerId={Number.isSafeInteger(id) && id > 0 ? id : null} />;
}
