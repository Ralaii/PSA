import { useParams } from "react-router";
import { Button } from "@/components/ui/button";
import { useEmployeeForEdit } from "@/hooks/useEmployees";
import { useEmployeeEditForm } from "@/hooks/useEmployeeEditForm";
import { useScrollSpy } from "@/hooks/useScrollSpy";
import { errorMessage } from "@/utils/apiError";
import { EDIT_SECTIONS } from "@/config/employee/employeeEditSections";
import EmployeeEditToolbar from "@/components/employeeEdit/EmployeeEditToolbar";
import EmployeeEditHeaderSection from "@/components/employeeEdit/EmployeeEditHeaderSection";
import EmployeeEditTabsList from "@/components/employeeEdit/EmployeeEditTabsList";
import EmployeeEditSection from "@/components/employeeEdit/EmployeeEditSection";
import EmployeeEditGeneralContent from "@/components/employeeEdit/EmployeeEditGeneralContent";
import EmployeeEditEmploymentContent from "@/components/employeeEdit/EmployeeEditEmploymentContent";
import EmployeeEditGovIdsContent from "@/components/employeeEdit/EmployeeEditGovIdsContent";
import { EmployeeEditSkeleton } from "@/components/skeleton/employee/EmployeeEditSkeleton";

// stable reference for the scroll spy
const SECTION_VALUES = EDIT_SECTIONS.map((s) => s.value);

// ---------- form body (mounted once the employee is loaded) ----------
function EmployeeEditBody({ employee, id }) {
  const { form, getTone, dirtyCount, saving, back, onSubmit } = useEmployeeEditForm(employee, id);
  const { active, scrollTo } = useScrollSpy(SECTION_VALUES);

  const content = {
    general: <EmployeeEditGeneralContent form={form} />,
    employment: <EmployeeEditEmploymentContent form={form} employee={employee} />,
    ids: <EmployeeEditGovIdsContent form={form} />,
  };

  return (
    <>
      <EmployeeEditToolbar
        employeeName={`${employee.firstName} ${employee.lastName}`}
        dirtyCount={dirtyCount}
        saving={saving}
        onBack={back}
        onDiscard={back}
        onSave={onSubmit}
      />

      <form onSubmit={onSubmit} noValidate>
        <div className="py-4">
          <EmployeeEditHeaderSection employee={employee} />
        </div>

        <EmployeeEditTabsList value={active} onChange={scrollTo} getTone={getTone} />

        <div className="space-y-4 pb-12 pt-4">
          {EDIT_SECTIONS.map((s) => (
            <EmployeeEditSection key={s.value} value={s.value} title={s.title} description={s.description}>
              {content[s.value]}
            </EmployeeEditSection>
          ))}
        </div>
      </form>
    </>
  );
}

// ---------- page ----------
function EmployeeEdit() {
  const { id } = useParams();
  const { data, isPending, isError, error, refetch } = useEmployeeForEdit(id);

  if (isPending) return <EmployeeEditSkeleton />;
  if (isError) {
    return (
      <div className="space-y-3 p-6">
        <p className="text-sm text-destructive">{errorMessage(error)}</p>
        <Button onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }
  return <EmployeeEditBody employee={data} id={id} />;
}

export default EmployeeEdit;