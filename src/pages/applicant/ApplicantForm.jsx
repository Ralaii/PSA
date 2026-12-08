import { useCallback, useState } from "react";
import { FormProvider, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { getErrorMessage, useApplication, useSubmitApplication } from "@/hooks/useApplicationForm";
import { SaveStatusContext } from "@/utils/SaveStatusContext";
import { withDefaults } from "@/config/applicant/ApplicantFormDefault";
import PersonalSection from "@/components/applicantForm/PersonalSection";
import InfoSection from "@/components/applicantForm/InfoSection";
import ContactSection from "@/components/applicantForm/ContactSection";
import CoverLetterSection from "@/components/applicantForm/CoverLetterSection";
import { EducationSection, WorkHistorySection } from "@/components/applicantForm/RepeatableSections";
import DocumentsSection from "@/components/applicantForm/DocumentSection";
import { FormSectionsSkeleton } from "@/components/skeleton/shared/FormSkeleton";

function ApplicationFormBody({ data }) {
  const form = useForm({ defaultValues: withDefaults(data) });
  const isDraft = data.status === "DRAFT";
  const submit = useSubmitApplication();
  const [submitError, setSubmitError] = useState("");
  const [statuses, setStatuses] = useState({});

  const report = useCallback(
    (id, status) => setStatuses((s) => (s[id] === status ? s : { ...s, [id]: status })),
    []
  );
  const values = Object.values(statuses);
  const anySaving = values.includes("saving");
  const anyError = values.includes("error");

  const onSubmit = form.handleSubmit(
    async () => {
      setSubmitError("");
      try {
        await submit.mutateAsync();
      } catch (err) {
        setSubmitError(getErrorMessage(err));
      }
    },
    () => setSubmitError("Please fill in the required fields.")
  );

  const chip = !isDraft
    ? "Submitted"
    : anySaving ? "Saving..."
    : anyError ? "Some changes couldn't be saved"
    : "All changes saved";

  return (
    <FormProvider {...form}>
      <SaveStatusContext.Provider value={report}>
        <form onSubmit={onSubmit} noValidate className="mx-auto max-w-5xl space-y-5 p-6">
          <div className="flex items-center justify-between">
            <p className="text-sm text-muted-foreground">* Required. Your answers are saved as you go.</p>
            <span className={`rounded-full px-3 py-1 text-xs ${anyError ? "bg-destructive/10 text-destructive" : "bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300"}`}>
              {chip}
            </span>
          </div>

          {!isDraft && (
            <p className="rounded-md border bg-muted p-3 text-sm">
              Your application has been submitted and can no longer be edited.
            </p>
          )}

          <div className="rounded-xl border bg-card p-6 text-card-foreground shadow-sm">
            {/* a disabled fieldset turns off every native input inside it */}
            <fieldset disabled={!isDraft} className="min-w-0">
              <PersonalSection enabled={isDraft} />
              <InfoSection enabled={isDraft} />
              <ContactSection enabled={isDraft} />
              <CoverLetterSection enabled={isDraft} />
              <WorkHistorySection enabled={isDraft} />
              <EducationSection enabled={isDraft} />
            </fieldset>

            <DocumentsSection disabled={!isDraft} />

            <div className="flex items-center justify-end gap-4 border-t pt-6">
              {submitError && <p className="text-sm text-destructive">{submitError}</p>}
              <Button type="submit" size="lg" disabled={!isDraft || anySaving || submit.isPending}>
                {submit.isPending ? "Submitting..." : "Submit Application"}
              </Button>
            </div>
          </div>
        </form>
      </SaveStatusContext.Provider>
    </FormProvider>
  );
}

function ApplicantForm() {
  const { data, isPending, isError, error, refetch } = useApplication();

  if (isPending) {
    return <FormSectionsSkeleton label="Loading your application…" sections={[4, 6, 6, 4]} className="p-6" />;
  }
  if (isError) {
    return (
      <div className="space-y-3 p-6">
        <p className="text-sm text-destructive">{getErrorMessage(error)}</p>
        <Button onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }
  return <ApplicationFormBody data={data} />;
}

export default ApplicantForm;