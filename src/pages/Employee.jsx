import { useCallback, useState } from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router";
import EmployeeToolbar from "../components/employee/EmployeeToolbar";
import { EMPLOYEE_TABS } from "@/config/employee/employeeTabs";
import EmployeeTable from "../components/employee/EmployeeTable";
import CoeTab from "../components/employee/CoeTab";
import { usePagination } from "../hooks/usePagination";
import { useQueryParams } from "../hooks/useQueryParams";
import { useUrlSearch } from "../hooks/useUrlSearch";
import { useEmployees } from "../hooks/useEmployees";
import EmployeeStatusFilter from "../components/employee/EmployeeStatusFilter";
import { EMPLOYEE_STATUS, EMPLOYEE_STATUS_FILTERS } from "@/config/employee/employeeStatus";

const PAGE_SIZE = 25;
// Status lives in the URL so it survives opening an employee and coming back.
const FILTER_DEFAULTS = { q: "", status: "ALL" };
const STATUS_VALUES = new Set(EMPLOYEE_STATUS_FILTERS.map((f) => f.value));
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

  const { values, set, resetKey } = useQueryParams(FILTER_DEFAULTS);
  const status = STATUS_VALUES.has(values.status) ? values.status : "ALL";
  const [page, setPage] = useState(0);
  const [searchText, setSearchText] = useUrlSearch(values.q, useCallback((v) => set("q", v), [set]));

  const q = values.q.trim();
  const { data, isPending, isError, isPlaceholderData } = useEmployees({
    page, size: PAGE_SIZE, q, status: status === "ALL" ? undefined : status,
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
  const goToCreate = () => navigate("/employee/new");

  return (
    <div>
      <EmployeeToolbar
        tab={tab}
        onTabChange={handleTabChange}
        pager={pager}
        disabled={isPlaceholderData}
        onAdd={goToCreate}
        search={searchText}
        onSearch={setSearchText}
      />

      <div className="mt-5">
        {tab === "records" ? (
          <div className="space-y-3">
            <EmployeeStatusFilter value={status} onChange={(v) => set("status", v)} />
            <EmployeeTable
              items={visible}
              isPending={isPending}
              isError={isError}
              dimmed={isPlaceholderData}
              query={q}
              statusLabel={EMPLOYEE_STATUS[status]?.label}
              onAdd={goToCreate}
              onPreviewCoe={openCoe}
              detailEmployee={detailEmployee}
            />
          </div>
        ) : (
          <CoeTab />
        )}
      </div>
    </div>
  );
}

export default Employee;