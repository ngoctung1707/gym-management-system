import { ExercisesScreen } from "@/components/exercises/exercises-screen";
import { exerciseIdOf } from "@/lib/exercises";

/** `?exercise=<id>` mở sẵn chi tiết một bài, dùng cho liên kết tới bài trùng tên. */
export default async function ExercisesPage({ searchParams }: PageProps<"/admin/exercises">) {
  return <ExercisesScreen exerciseId={exerciseIdOf((await searchParams).exercise)} />;
}
