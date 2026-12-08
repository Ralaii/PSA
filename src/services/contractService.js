import api from "./api";
import { fileService } from "./fileService";

// Employee > View Contract: the contract period on the employee's record, plus the optional
// scanned contract files (documents of type CONTRACT).
export const contractService = {
  list: (employeeId) => api.get(`/api/employees/${employeeId}/contracts`).then((r) => r.data),

  upload: ({ employeeId, file }) => fileService.upload({ employeeId, type: "CONTRACT", file }),

  open: (documentId) => fileService.open(documentId),
};
