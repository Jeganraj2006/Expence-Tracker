import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import TransactionForm from '../components/TransactionForm.jsx';
import { money } from '../format.js';

export default function Transactions() {
  const [categories, setCategories] = useState([]);
  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [filters, setFilters] = useState({ type: '', categoryId: '', from: '', to: '', search: '' });
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setError('');
    try {
      setData(await api.transactions({ ...filters, page, size: 10 }));
    } catch (e) {
      setError(e.message);
    }
  }, [filters, page]);

  useEffect(() => { api.categories().then(setCategories).catch((e) => setError(e.message)); }, []);
  useEffect(() => { load(); }, [load]);

  const setFilter = (k) => (e) => { setPage(0); setFilters({ ...filters, [k]: e.target.value }); };
  const reset = () => { setPage(0); setFilters({ type: '', categoryId: '', from: '', to: '', search: '' }); };

  const remove = async (t) => {
    if (!window.confirm(`Delete "${t.description || t.categoryName}" (${money(t.amount)})?`)) return;
    try {
      await api.deleteTransaction(t.id);
      load();
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div>
      <div className="page-head"><h2>Transactions</h2></div>
      <TransactionForm
        editing={editing}
        categories={categories}
        onSaved={() => { setEditing(null); load(); }}
        onCancel={() => setEditing(null)}
      />

      <div className="card">
        <div className="filters">
          <select value={filters.type} onChange={setFilter('type')}>
            <option value="">All types</option>
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
          </select>
          <select value={filters.categoryId} onChange={setFilter('categoryId')}>
            <option value="">All categories</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.type.toLowerCase()})</option>)}
          </select>
          <input type="date" value={filters.from} onChange={setFilter('from')} title="From" />
          <input type="date" value={filters.to} onChange={setFilter('to')} title="To" />
          <input placeholder="Search description…" value={filters.search} onChange={setFilter('search')} />
          <button className="btn ghost" onClick={reset}>Reset</button>
        </div>

        {error && <div className="error">{error}</div>}
        <table>
          <thead>
            <tr><th>Date</th><th>Description</th><th>Category</th><th className="num">Amount</th><th /></tr>
          </thead>
          <tbody>
            {data.content.length === 0 && <tr><td colSpan="5" className="muted center">No transactions found.</td></tr>}
            {data.content.map((t) => (
              <tr key={t.id}>
                <td>{t.date}</td>
                <td>{t.description || <span className="muted">—</span>}</td>
                <td>{t.categoryName}</td>
                <td className={`num ${t.type === 'INCOME' ? 'pos' : 'neg'}`}>{t.type === 'INCOME' ? '+' : '−'} {money(t.amount)}</td>
                <td className="actions">
                  <button className="btn small ghost" onClick={() => { setEditing(t); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>Edit</button>
                  <button className="btn small danger" onClick={() => remove(t)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        <div className="pager">
          <span className="muted">{data.totalElements} transaction(s)</span>
          <div>
            <button className="btn small ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>← Prev</button>
            <span className="muted"> Page {data.totalPages === 0 ? 0 : page + 1} of {data.totalPages} </span>
            <button className="btn small ghost" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next →</button>
          </div>
        </div>
      </div>
    </div>
  );
}
