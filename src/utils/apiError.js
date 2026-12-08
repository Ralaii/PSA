export const errorStatus = (err) => err?.status;
export const errorMessage = (err) => err?.message ?? "Something went wrong.";