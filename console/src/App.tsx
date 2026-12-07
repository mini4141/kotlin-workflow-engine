import { useCallback, useEffect, useState } from "react";
import { CaseItem, createCase, decide, getCase, listCases } from "./api";

export function App() {
  const [applicant, setApplicant] = useState("Alice Example");
  const [amount, setAmount] = useState(12000);
  const [tasks, setTasks] = useState<CaseItem[]>([]);
  const [history, setHistory] = useState<CaseItem[]>([]);
  const [selected, setSelected] = useState<CaseItem | null>(null);
  const [error, setError] = useState("");

  const refresh = useCallback(async () => {
    try {
      const [open, all] = await Promise.all([listCases(true), listCases(false)]);
      setTasks(open);
      setHistory(all);
      setSelected((s) => (s ? all.find((c) => c.id === s.id) ?? s : s));
      setError("");
    } catch (e) {
      setError(String(e));
    }
  }, []);

  useEffect(() => {
    void refresh();
    const t = setInterval(() => void refresh(), 2000);
    return () => clearInterval(t);
  }, [refresh]);

  const open = async (c: CaseItem) => setSelected(await getCase(c.id));

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    await createCase(applicant, amount);
    await refresh();
  };

  const decideCase = async (c: CaseItem, approved: boolean) => {
    await decide(c.id, approved);
    setTimeout(() => void refresh(), 800);
  };

  return (
    <main>
      <h1>Case console</h1>
      {error && <p className="error">{error}</p>}

      <section>
        <h2>New case</h2>
        <form onSubmit={submit}>
          <input aria-label="applicant" value={applicant} onChange={(e) => setApplicant(e.target.value)} />
          <input aria-label="amount" type="number" value={amount} onChange={(e) => setAmount(Number(e.target.value))} />
          <button type="submit" data-testid="submit-case">Submit case</button>
        </form>
      </section>

      <section>
        <h2>Open tasks</h2>
        <table data-testid="tasks">
          <thead><tr><th>#</th><th>Applicant</th><th>Amount</th><th>Risk</th><th></th></tr></thead>
          <tbody>
            {tasks.length === 0 && <tr><td colSpan={5}>No open tasks</td></tr>}
            {tasks.map((c) => (
              <tr key={c.id} data-testid={`task-${c.id}`}>
                <td>{c.id}</td><td>{c.applicant}</td><td>{c.amount}</td><td>{c.riskScore ?? "-"}</td>
                <td>
                  <button data-testid={`approve-${c.id}`} onClick={() => void decideCase(c, true)}>Approve</button>{" "}
                  <button data-testid={`reject-${c.id}`} onClick={() => void decideCase(c, false)}>Reject</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section>
        <h2>History</h2>
        <table data-testid="history">
          <thead><tr><th>#</th><th>Applicant</th><th>Amount</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {history.map((c) => (
              <tr key={c.id} data-testid={`case-${c.id}`}>
                <td>{c.id}</td><td>{c.applicant}</td><td>{c.amount}</td>
                <td><span className={`status ${c.status.toLowerCase()}`} data-testid={`status-${c.id}`}>{c.status}</span></td>
                <td><button onClick={() => void open(c)}>Steps</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      {selected && (
        <section data-testid="detail">
          <h2>Case {selected.id} steps</h2>
          <ol>
            {selected.steps.map((s) => <li key={s.step}>{s.step} <small>{new Date(s.at).toLocaleTimeString()}</small></li>)}
          </ol>
        </section>
      )}
    </main>
  );
}
