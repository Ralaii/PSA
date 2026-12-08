import { useState } from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router";
import EmployeeToolbar, { EMPLOYEE_TABS } from "../components/employee/EmployeeToolbar";
import EmployeeTable from "../components/employee/EmployeeTable";
import CoeTab from "../components/employee/CoeTab";
import { usePagination } from "../hooks/usePagination";
import { useQueryParams } from "../hooks/useQueryParams";
import { useEmployees } from "../hooks/useEmployees";

const PAGE_SIZE = 25;
const FILTER_DEFAULTS = { q: "" };
const TAB_VALUES = EMPLOYEE_TABS.map((t) => t.value);

function Employee() {
  const navigate = useNavigate();
  const { search } = useLocation();

  // Read separately from useQueryParams so switching tabs doesn't reset paging.
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get("tab");
  const tab = TAB_VALUES.includes(requestedTab) ? requestedTab : "records";

  const handleTabChange = (value) =>
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("tab", value);
      return next;
    });

  const { values, resetKey } = useQueryParams(FILTER_DEFAULTS);
  const [page, setPage] = useState(0);

  const { data, isPending, isError } = useEmployees({
    page, size: PAGE_SIZE, q: values.q.trim(),
  });

  const employees = data?.content ?? [];

  const pager = usePagination(employees, PAGE_SIZE, {
    resetKey,
    page,
    setPage,
    serverTotal: data?.totalElements ?? 0,
  });
  const visible = pager.pageItems;

  // Jumps to the COE tab with this employee picked. Not `replace`, so Back returns to Records.
  const openCoe = (employee) => {
    if (!employee?.id) return;
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("tab", "coe");
      next.set("employee", employee.id);
      return next;
    });
  };

  const detailEmployee = (e) => `${e.id}${search}`;

  return (
    <div>
      <EmployeeToolbar
        tab={tab}
        onTabChange={handleTabChange}
        pager={pager}
        onPrev={pager.prev}
        onNext={pager.next}
        // onAdd={() => navigate("new")}  ← wire to your add-employee route
      />

      <div className="mt-16.5">
        {tab === "records" ? (
          <EmployeeTable
            items={visible}
            isPending={isPending}
            isError={isError}
            onPreviewCoe={openCoe}
            detailEmployee={detailEmployee}
          />
        ) : (
          <CoeTab />
        )}
      </div>
    </div>
  );
}

export default Employee;