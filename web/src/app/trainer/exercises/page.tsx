import { TrainerExercisesScreen } from "@/components/exercises/trainer-exercises-screen";
import { exerciseIdOf } from "@/lib/exercises";

/** `?exercise=<id>` mở sẵn chi tiết một bài, dùng cho liên kết tới bài trùng tên. */
export default async function TrainerExercisesPage({ searchParams }: PageProps<"/trainer/exercises">) {
  return <TrainerExercisesScreen exerciseId={exerciseIdOf((await searchParams).exercise)} />;
}
