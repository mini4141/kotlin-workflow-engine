export interface Step {
  step: string;
  at: string;
}

export interface CaseItem {
  id: number;
  applicant: string;
  amount: number;
  status: string;
  createdAt: string;
  riskScore: number | null;
  instanceKey: number | null;
  steps: Step[];
}

async function json<T>(res: Response): Promise<T> {
  if (!res.ok) throw new Error(`${res.status} ${res.statusText}`);
  return res.json() as Promise<T>;
}

export const listCases = (open: boolean) =>
  fetch(`/api/cases?open=${open}`).then((r) => json<CaseItem[]>(r));

export const getCase = (id: number) => fetch(`/api/cases/${id}`).then((r) => json<CaseItem>(r));

export const createCase = (applicant: string, amount: number) =>
  fetch("/api/cases", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ applicant, amount }),
  }).then((r) => json<CaseItem>(r));

export const decide = (id: number, approved: boolean) =>
  fetch(`/api/cases/${id}/decision`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ approved }),
  }).then((r) => {
    if (!r.ok) throw new Error(`${r.status} ${r.statusText}`);
  });
