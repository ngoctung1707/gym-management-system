import { notFound } from "next/navigation";
import { PlanReviewScreen } from "@/components/plan-reviews/plan-review-screen";
import { exerciseIdOf } from "@/lib/exercises";

export default async function TrainerPlanPage({ params }: PageProps<"/trainer/plans/[id]">) {
  const planId = exerciseIdOf((await params).id);
  if (planId === null) {
    notFound();
  }
  return <PlanReviewScreen key={planId} planId={planId} />;
}
