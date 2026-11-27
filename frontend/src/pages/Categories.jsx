import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';

const blank = { name: '', type: 'EXPENSE', discretionary: false, elasticity: 0 };

export default function Categories() {
  const [list, setList] = useState([]);
  const [form, setForm] = useState(blank);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => api.categories().then(setList).catch((e) => setError(e.message)), []);
  useEffect(() => { load(); }, [load]);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const body = { ...form, elasticity: Number(form.elasticity) };
      if (editingId) await api.updateCategory(editingId, body);
      else await api.createCategory(body);
      setForm(blank);
      setEditingId(null);
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  const edit = (c) => {
    setEditingId(c.id);
    setForm({ name: c.name, type: c.type, discretionary: c.discretionary, elasticity: c.elasticity });
  };

  const remove = async (c) => {
    if (!window.confirm(`Delete category "${c.name}"?`)) return;
    setError('');
    try {
      await api.deleteCategory(c.id);
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  const isExpense = form.type === 'EXPENSE';

  return (
    <div>
      <div className="page-head"><h2>Categories</h2></div>

      <form className="card form-grid" onSubmit={submit}>
        <h3>{editingId ? 'Edit category' : 'Add category'}</h3>
        <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={100} /></label>
        <label>Type
          <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
            <option value="EXPENSE">Expense</option>
            <option value="INCOME">Income</option>
          </select>
        </label>
        {isExpense && (
          <>
            <label className="check">
              <input type="checkbox" checked={form.discretionary} onChange={(e) => setForm({ ...form, discretionary: e.target.checked })} />
              Discretionary (flexible) spending
            </label>
            <label>Flexibility (0 = fixed, 1 = easy to cut): {Number(form.elasticity).toFixed(2)}
              <input type="range" min="0" max="1" step="0.05" value={form.elasticity} onChange={(e) => setForm({ ...form, elasticity: e.target.value })} />
            </label>
          </>
        )}
        {error && <div className="error wide">{error}</div>}
        <div className="wide row">
          <button className="btn primary">{editingId ? 'Update' : 'Add'}</button>
          {editingId && <button type="button" className="btn ghost" onClick={() => { setEditingId(null); setForm(blank); }}>Cancel</button>}
        </div>
      </form>

      <div className="card">
        <table>
          <thead><tr><th>Name</th><th>Type</th><th>Kind</th><th className="num">Flexibility</th><th /></tr></thead>
          <tbody>
            {list.map((c) => (
              <tr key={c.id}>
                <td>{c.name}</td>
                <td>{c.type === 'INCOME' ? 'Income' : 'Expense'}</td>
                <td>{c.type === 'EXPENSE' ? (c.discretionary ? 'Discretionary' : 'Mandatory') : '—'}</td>
                <td className="num">{c.type === 'EXPENSE' ? c.elasticity.toFixed(2) : '—'}</td>
                <td className="actions">
                  <button className="btn small ghost" onClick={() => edit(c)}>Edit</button>
                  <button className="btn small danger" onClick={() => remove(c)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
