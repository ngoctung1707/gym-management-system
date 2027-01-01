import { Card } from "@/components/ui/card";
import { formatDate, formatNumber } from "@/lib/format";
import { impactText, levelText, regionText } from "@/lib/exercises";
import { genderText, shortDay, type TrainerPlanDetail } from "@/lib/plan-reviews";
import type { Schemas } from "@/lib/api";

const findingText: Record<Schemas["FindingType"], string> = {
  HIGH_BMI: "BMI cao",
  HIGH_BODY_FAT: "Tỷ lệ mỡ cao",
  HIGH_VISCERAL_FAT: "Mỡ nội tạng cao",
  LOW_MUSCLE_MASS: "Khối cơ xương thấp",
};

/** Hồ sơ hiện tại của học viên, có thể đã đổi sau khi gửi kế hoạch. */
export function MemberCard({ detail }: { detail: TrainerPlanDetail }) {
  const { member, gender, age, trainingProfile: profile, assessment, plan } = detail;
  const facts: [string, string][] = [
    ["Mục tiêu", profile.goal.name],
    ["Trình độ", levelText[profile.level]],
    ["Ngày rảnh", profile.availableDays.map(shortDay).join(", ")],
    ["Thời lượng tối đa", `${profile.maxSessionMinutes} phút/buổi`],
    ["Vùng đang đau", profile.injuredRegions.map((region) => regionText[region]).join(", ") || "Không khai"],
    ["Nhóm cơ ưu tiên", profile.focusMuscleGroups.map(({ name }) => name).join(", ") || "Không chọn"],
  ];
  return (
    <Card aria-labelledby="ho-so">
      <h2 id="ho-so" className="type-web-h3">
        Hồ sơ
      </h2>
      <p className="type-body-m-strong">{`${genderText[gender]} · ${age} tuổi · ${member.memberCode}`}</p>
      <dl className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-4 gap-y-1">
        {facts.map(([term, text]) => (
          <div key={term} className="contents">
            <dt className="text-text-secondary">{term}</dt>
            <dd className="break-words">{text}</dd>
          </div>
        ))}
      </dl>
      {profile.note && (
        <p className="break-words whitespace-pre-line">
          <span className="text-text-secondary">Ghi chú:</span> {profile.note}
        </p>
      )}
      <h3 className="mt-2 type-body-m-strong">Thể trạng</h3>
      {assessment ? (
        <>
          <p>
            {`BMI ${formatNumber(assessment.bmi)} · Mức va đập tối đa: ${impactText[assessment.maxImpactLevel].toLowerCase()}`}
          </p>
          {assessment.findings.length > 0 && (
            <ul className="flex flex-col gap-1">
              {assessment.findings.map(({ type, measuredValue, effect }) => (
                <li key={type}>{`${findingText[type]} (${formatNumber(measuredValue)}): ${effect}`}</li>
              ))}
            </ul>
          )}
          {plan.basedOnMeasuredAt && (
            <p className="text-text-secondary">{`Kế hoạch dựa trên chỉ số đo ngày ${formatDate(new Date(plan.basedOnMeasuredAt))}.`}</p>
          )}
          <p className="text-text-secondary">{assessment.disclaimer}</p>
        </>
      ) : (
        <p className="text-text-secondary">Chưa có chỉ số cơ thể.</p>
      )}
    </Card>
  );
}
