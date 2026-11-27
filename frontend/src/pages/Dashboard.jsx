import { useCallback, useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { api } from '../api.js';
import { useAuth } from '../AuthContext.jsx';
import { currentMonth, MONTHS, money, percent } from '../format.js';

const COLORS = ['#4f46e5', '#06b6d4', '#f59e0b', '#ef4444', '#10b981', '#8b5cf6', '#ec4899', '#84cc16', '#f97316', '#14b8a6', '#64748b'];

export default function Dashboard() {
  const { user, setUser } = useAuth();
  const [month, setMonth] = useState(currentMonth());
  const [summary, setSummary] = useState(null);
  const [trend, setTrend] = useState([]);
  const [cats, setCats] = useState([]);
  const [insights, setInsights] = useState(null);
  const [goal, setGoal] = useState(user.monthlySavingsGoal ?? 0);
  const [error, setError] = useState('');
  const [saved, setSaved] = useState(false);

  const load = useCallback(async () => {
    setError('');
    try {
      const [s, t, c, i] = await Promise.all([
        api.summary(month),
        api.trend(month.slice(0, 4)),
        api.categoryReport(month),
        api.insights(month),
      ]);
      setSummary(s);
      setTrend(t.map((p) => ({ name: MONTHS[p.month - 1], Income: Number(p.income), Expense: Number(p.expense) })));
      setCats(c.map((x) => ({ name: x.category, value: Number(x.total) })));
      setInsights(i);
    } catch (e) {
      setError(e.message);
    }
  }, [month]);

  useEffect(() => { load(); }, [load]);

  const saveGoal = async (e) => {
    e.preventDefault();
    try {
      const updated = await api.setGoal(goal === '' ? 0 : goal);
      setUser(updated);
      setSaved(true);
      setTimeout(() => setSaved(false), 1500);
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <div className="page-head">
        <h2>Dashboard</h2>
        <input type="month" value={month} onChange={(e) => e.target.value && setMonth(e.target.value)} />
      </div>
      {error && <div className="error">{error}</div>}

      {summary && (
        <div className="grid cards">
          <div className="card stat"><span>Income</span><strong className="pos">{money(summary.totalIncome)}</strong></div>
          <div className="card stat"><span>Expenses</span><strong className="neg">{money(summary.totalExpense)}</strong></div>
          <div className="card stat"><span>Net savings</span><strong className={Number(summary.netSavings) >= 0 ? 'pos' : 'neg'}>{money(summary.netSavings)}</strong></div>
          <div className="card stat"><span>Savings rate</span><strong>{percent(summary.savingsRate)}</strong></div>
        </div>
      )}

      <div className="grid two">
        <div className="card">
          <h3>Income vs expense · {month.slice(0, 4)}</h3>
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={trend}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="name" />
              <YAxis />
              <Tooltip formatter={(v) => money(v)} />
              <Legend />
              <Bar dataKey="Income" fill="#10b981" />
              <Bar dataKey="Expense" fill="#ef4444" />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="card">
          <h3>Spending by category</h3>
          {cats.length === 0 ? (
            <p className="muted">No expenses recorded for this month.</p>
          ) : (
            <ResponsiveContainer width="100%" height={280}>
              <PieChart>
                <Pie data={cats} dataKey="value" nameKey="name" outerRadius={95} label={(d) => d.name}>
                  {cats.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}
                </Pie>
                <Tooltip formatter={(v) => money(v)} />
              </PieChart>
            </ResponsiveContainer>
          )}
        </div>
      </div>

      {insights && (
        <div className="card">
          <div className="page-head">
            <h3>Spending insights</h3>
            <form className="inline" onSubmit={saveGoal}>
              <label className="inline">Monthly savings goal (₹)
                <input type="number" min="0" step="0.01" value={goal} onChange={(e) => setGoal(e.target.value)} />
              </label>
              <button className="btn primary">{saved ? 'Saved ✓' : 'Save goal'}</button>
            </form>
          </div>

          <div className="grid cards">
            <div className="stat-sm"><span>Spending profile</span><strong className={`badge ${insights.spendingProfile.toLowerCase().split(' ')[0]}`}>{insights.spendingProfile}</strong></div>
            <div className="stat-sm"><span>Financial stress score</span><strong>{insights.stressScore.toFixed(3)}</strong></div>
            <div className="stat-sm"><span>Mandatory / income</span><strong>{percent(insights.mandatoryRatio)}</strong></div>
            <div className="stat-sm"><span>Discretionary / income</span><strong>{percent(insights.discretionaryRatio)}</strong></div>
          </div>

          {Number(insights.savingsGoal) === 0 ? (
            <p className="muted">Set a monthly savings goal to get personalised suggestions on where to cut back.</p>
          ) : Number(insights.savingsGap) === 0 ? (
            <p className="pos">🎉 You have met your savings goal this month.</p>
          ) : (
            <>
              <p>
                You are <strong className="neg">{money(insights.savingsGap)}</strong> short of your goal.{' '}
                {insights.optimizationFeasible
                  ? 'Trimming these categories would close the gap:'
                  : 'Even trimming every flexible category would not fully close the gap, but these cuts help most:'}
              </p>
              <table>
                <thead><tr><th>Category</th><th className="num">Spent</th><th className="num">Suggested cut</th></tr></thead>
                <tbody>
                  {insights.suggestions.map((s) => (
                    <tr key={s.category}>
                      <td>{s.category}</td>
                      <td className="num">{money(s.currentSpend)}</td>
                      <td className="num neg">− {money(s.suggestedCut)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </>
          )}
        </div>
      )}
    </div>
  );
}
