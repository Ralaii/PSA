import { useWatch } from "react-hook-form";
import { useEmployeeCreateForm } from "@/hooks/useEmployeeCreateForm";
import { useScrollSpy } from "@/hooks/useScrollSpy";
import { usePositions } from "@/hooks/usePosition";
import { useBranches } from "@/hooks/useBranch";
import { CREATE_SECTIONS, createRules } from "@/config/employee/employeeCreateForm";
import EmployeeEditToolbar from "@/components/employeeEdit/EmployeeEditToolbar";
import EmployeeEditHeaderSection from "@/components/employeeEdit/EmployeeEditHeaderSection";
import EmployeeEditTabsList from "@/components/employeeEdit/EmployeeEditTabsList";
import EmployeeEditSection from "@/components/employeeEdit/EmployeeEditSection";
import EmployeeEditGeneralContent from "@/components/employeeEdit/EmployeeEditGeneralContent";
import EmployeeEditGovIdsContent from "@/components/employeeEdit/EmployeeEditGovIdsContent";
import EmployeeCreateEmploymentContent from "@/components/employeeCreate/EmployeeCreateEmploymentContent";

// stable reference for the scroll spy
const SECTION_VALUES = CREATE_SECTIONS.map((s) => s.value);
const HEADER_FIELDS = ["firstName", "lastName", "employeeNumber", "positionId", "branchId"];

// Live preview of the header while HR fills in the form.
function CreateHeader({ control }) {
  const [firstName, lastName, employeeNumber, positionId, branchId] = useWatch({ control, name: HEADER_FIELDS });
  const positions = usePositions();
  const branches = useBranches();

  const preview = {
    firstName,
    lastName,
    employeeNumber,
    position: positions.data?.find((p) => p.id === positionId)?.name,
    branchName: branches.data?.find((b) => b.id === branchId)?.name,
  };
  return <EmployeeEditHeaderSection employee={preview} fallbackName="New employee" />;
}

function EmployeeCreate() {
  const { active, scrollTo } = useScrollSpy(SECTION_VALUES);
  const { form, getTone, dirtyCount, saving, back, onSubmit } = useEmployeeCreateForm(scrollTo);

  const content = {
    general: <EmployeeEditGeneralContent form={form} rules={createRules} />,
    employment: <EmployeeCreateEmploymentContent form={form} />,
    ids: <EmployeeEditGovIdsContent form={form} tinHint="9, 12 or 14 digits" />,
  };

  return (
    <>
      <EmployeeEditToolbar
        title="New"
        backLabel="Back to employees"
        saveLabel="Create employee"
        savingLabel="Creating..."
        dirtyCount={dirtyCount}
        saving={saving}
        onBack={back}
        onDiscard={back}
        onSave={onSubmit}
      />

      <form onSubmit={onSubmit} noValidate>
        <div className="py-4">
          <CreateHeader control={form.control} />
        </div>

        <EmployeeEditTabsList value={active} onChange={scrollTo} getTone={getTone} sections={CREATE_SECTIONS} />

        <div className="space-y-4 pb-12 pt-4">
          {CREATE_SECTIONS.map((s) => (
            <EmployeeEditSection key={s.value} value={s.value} title={s.title} description={s.description}>
              {content[s.value]}
            </EmployeeEditSection>
          ))}
        </div>
      </form>
    </>
  );
}

export default EmployeeCreate;
