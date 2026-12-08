import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { settingsService } from "@/services/settingsService";
import { useToastMutation } from "@/hooks/useToastMutation";

// Server-side settings. (UI preferences like the sidebar live in SettingContext.)
export const settingsKeys = {
  coe: ["settings", "coe"],
  footerLogos: ["settings", "coe", "footer-logos"],
  audit: (params) => ["settings", "audit", params],
  auditAll: ["settings", "audit"],
};

export const useCoeSettings = () =>
  useQuery({
    queryKey: settingsKeys.coe,
    queryFn: settingsService.getCoe,
    retry: false,
  });

export const useUpdateCoeSettings = () =>
  useToastMutation({
    mutationFn: (body) => settingsService.updateCoe(body),
    invalidateKeys: [settingsKeys.coe, settingsKeys.auditAll],
    messages: {
      loading: "Saving signatory…",
      success: "COE signatory saved",
      error: "Failed to save the signatory",
    },
  });

export const useFooterLogos = () =>
  useQuery({
    queryKey: settingsKeys.footerLogos,
    queryFn: settingsService.listFooterLogos,
    retry: false,
  });

export const useAddFooterLogo = () =>
  useToastMutation({
    mutationFn: (body) => settingsService.addFooterLogo(body),
    invalidateKeys: [settingsKeys.footerLogos, settingsKeys.auditAll],
    messages: {
      loading: "Uploading logo…",
      success: "Footer logo added",
      error: "Failed to add the logo",
    },
  });

export const useSetDefaultFooterLogo = () =>
  useToastMutation({
    mutationFn: (id) => settingsService.setDefaultFooterLogo(id),
    invalidateKeys: [settingsKeys.footerLogos, settingsKeys.auditAll],
    messages: {
      loading: "Updating default…",
      success: "Default footer logo set",
      error: "Failed to set the default",
    },
  });

export const useDeleteFooterLogo = () =>
  useToastMutation({
    mutationFn: (id) => settingsService.deleteFooterLogo(id),
    invalidateKeys: [settingsKeys.footerLogos, settingsKeys.auditAll],
    messages: {
      loading: "Deleting logo…",
      success: "Footer logo deleted",
      error: "Failed to delete the logo",
    },
  });

export const useAuditLogs = (params) =>
  useQuery({
    queryKey: settingsKeys.audit(params),
    queryFn: () => settingsService.getAuditLogs(params),
    placeholderData: keepPreviousData,
    retry: false,
  });
