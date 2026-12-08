import { Link } from "react-router";
import { BsArrowLeft } from "react-icons/bs";
import Card from "@/components/ui/Card";

export function EmployeeErrorCard({ error }) {
  const message =
    error?.response?.data?.message ?? error?.message ?? "Something went wrong";

  return (
    <Card className="mx-4 mt-10 flex flex-col items-center px-6 py-12 text-center">
      <p className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">
        This employee couldn't be loaded
      </p>
      <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">{message}</p>
      <Link
        to="/employee"
        className="mt-4 inline-flex items-center gap-1.5 text-sm font-medium text-blue-600 hover:underline dark:text-blue-400"
      >
        <BsArrowLeft aria-hidden="true" />
        Back to employees
      </Link>
    </Card>
  );
}
