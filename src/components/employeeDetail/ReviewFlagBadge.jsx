import Badge from "@/components/ui/Badge";

/** Shown at 1,800 days of recorded service: a review aid for staff, not a CSE-PR eligibility decision. */
function ReviewFlagBadge({ serviceLength, className = "" }) {
  if (!serviceLength?.reviewDue) return null;
  return (
    <span className={className} title={`${serviceLength.days.toLocaleString()} days recorded (review point: 1,800). Service in other agencies isn't counted.`}>
      <Badge cls="bg-amber-50 text-amber-800 dark:bg-amber-950/50 dark:text-amber-300">For review · 5 yrs</Badge>
    </span>
  );
}

export default ReviewFlagBadge;
