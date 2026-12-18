import { useEffect, useState } from "react";
import {
  approveRequest,
  createRequest,
  fetchHealth,
  fetchMaterials,
  fetchMonthlyReport,
  fetchRequests,
  fetchRequestHistory,
  increaseRequest,
  issueRequest,
} from "./api/requestsApi";

const INITIAL_FORM = {
  materialId: "1",
  departmentName: "",
  neededDate: "2026-12-24",
  quantity: "10",
};

const STATUS_LABELS = {
  PENDING: "Chờ duyệt",
  APPROVED: "Đã duyệt",
  ISSUED: "Đã xuất",
  REJECTED: "Từ chối",
};

const CATEGORY_LABELS = {
  OFFICE: "Văn phòng phẩm",
  CLEANING: "Vệ sinh",
  IT: "Thiết bị tin học",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [materials, setMaterials] = useState([]);
  const [requests, setRequests] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", month: "" });
  const [banner, setBanner] = useState(null);
  const [historyRequestId, setHistoryRequestId] = useState(null);
  const [history, setHistory] = useState([]);
  const [reportMonth, setReportMonth] = useState("");
  const [report, setReport] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, requestsData, materialsData] = await Promise.all([
        fetchHealth(),
        fetchRequests(nextFilters),
        fetchMaterials(),
      ]);
      setToday(healthData.today);
      setRequests(requestsData.requests);
      setMaterials(materialsData.materials);
      if (!reportMonth && healthData.today) {
        const defaultMonth = healthData.today.slice(0, 7);
        setReportMonth(defaultMonth);
        const reportData = await fetchMonthlyReport(defaultMonth);
        setReport(reportData);
      } else if (reportMonth) {
        const reportData = await fetchMonthlyReport(reportMonth);
        setReport(reportData);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  async function handleCreate(event) {
    event.preventEvent();
  }

  async function handleApprove(requestId) {
    try {
      await approveRequest(requestId);
      setBanner({ type: "ok", text: `Đã duyệt yêu cầu #${requestId}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleIncrease(requestId, currentQuantity) {
    const raw = window.prompt(`Số lượng mới (hiện tại ${currentQuantity})`);
    if (raw === null || raw.trim() === "") return;
    const newQuantity = Number(raw);
    if (!Number.isInteger(newQuantity)) {
      setBanner({ type: "err", text: "newQuantity must be a whole number" });
      return;
    }
    try {
      await increaseRequest(requestId, { newQuantity });
      setBanner({ type: "ok", text: `Đã tăng yêu cầu #${requestId}` });
      if (historyRequestId === requestId) {
        await handleHistory(requestId);
      }
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleHistory(requestId) {
    try {
      const data = await fetchRequestHistory(requestId);
      setHistoryRequestId(requestId);
      setHistory(data.history);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleIssue(requestId) {
    const raw = window.prompt("Hình thức giao (PICKUP hoặc DOOR)", "PICKUP");
    if (raw === null) return;
    try {
      const updated = await issueRequest(requestId, { deliveryType: raw });
      setBanner({ type: "ok", text: `Đã xuất kho yêu cầu #${requestId} · Tổng tiền: ${money(updated.totalAmount)}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function loadReport(targetMonth = reportMonth) {
    try {
      const data = await fetchMonthlyReport(targetMonth);
      setReport(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>StockRoom</h1>
      <div className="meta">Quản lý xuất kho vật tư · Ngày hệ thống: {today}</div>
      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Vật tư trong kho</h3>
        <table>
          <thead><tr><th>ID</th><th>Vật tư</th><th>Loại</th><th>Quy cách</th><th>Đơn giá</th><th>Tồn kho</th></tr></thead>
          <tbody>{materials.map((material) => (
            <tr key={material.id}><td>{material.id}</td><td>{material.name}</td><td>{CATEGORY_LABELS[material.category] || material.category}</td><td>{material.packSize} {material.unit}</td><td>{money(material.unitPrice)}</td><td>{material.stockQuantity} {material.unit}</td></tr>
          ))}</tbody>
        </table>
      </div>

      <div className="card">
        <h3>Tạo yêu cầu xuất kho</h3>
        <form className="form-grid" onSubmit={async (event) => {
          event.preventDefault();
          try {
            const data = await createRequest({ ...form, materialId: Number(form.materialId), quantity: Number(form.quantity) });
            setBanner({ type: "ok", text: `Đã tạo yêu cầu #${data.request.id}` });
            setForm(INITIAL_FORM);
            await refreshList();
          } catch (err) {
            setBanner({ type: "err", text: err.message });
          }
        }}>
          <select value={form.materialId} onChange={(e) => setForm({ ...form, materialId: e.target.value })}>
            {materials.map((material) => <option key={material.id} value={material.id}>{material.name} (quy cách {material.packSize})</option>)}
          </select>
          <input placeholder="Phòng ban" value={form.departmentName} onChange={(e) => setForm({ ...form, departmentName: e.target.value })} />
          <span />
          <label>Ngày cần <input type="date" value={form.neededDate} onChange={(e) => setForm({ ...form, neededDate: e.target.value })} /></label>
          <label>Số lượng <input type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} /></label>
          <button type="submit">Tạo yêu cầu</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <input type="month" value={filters.month} onChange={(e) => changeFilter("month", e.target.value)} />
        </div>
        <table>
          <thead><tr><th>ID</th><th>Vật tư</th><th>Phòng ban</th><th>Ngày cần</th><th>Số lượng</th><th>Tiền hàng</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
          <tbody>{requests.map((request) => (
            <tr key={request.id}>
              <td>{request.id}</td><td>{request.material?.name}</td><td>{request.departmentName}</td><td>{request.neededDate}</td><td>{request.quantity} {request.material?.unit}</td><td>{money(request.status === "ISSUED" ? request.totalAmount : request.baseAmount + request.addedAmount)}</td><td>{STATUS_LABELS[request.status] || request.status}</td>
              <td>
                <div className="actions">
                  {request.status === "PENDING" && <button onClick={() => handleApprove(request.id)}>Duyệt</button>}
                  {(request.status === "PENDING" || request.status === "APPROVED") && <button onClick={() => handleIncrease(request.id, request.quantity)}>Tăng</button>}
                  {request.status === "APPROVED" && <button onClick={() => handleIssue(request.id)}>Xuất kho</button>}
                  <button className="secondary" onClick={() => handleHistory(request.id)}>Lịch sử</button>
                </div>
              </td>
            </tr>
          ))}</tbody>
        </table>
      </div>

      {historyRequestId && (
        <div className="card">
          <h3>Lịch sử tăng số lượng — yêu cầu #{historyRequestId}</h3>
          <table>
            <thead><tr><th>ID</th><th>Số cũ</th><th>Số mới</th><th>Đơn vị thêm</th><th>Phí</th><th>Ngày thực hiện</th></tr></thead>
            <tbody>{history.map((item) => <tr key={item.id}><td>{item.id}</td><td>{item.oldQuantity}</td><td>{item.newQuantity}</td><td>{item.addedQuantity}</td><td>{money(item.fee)}</td><td>{item.performedDate}</td></tr>)}</tbody>
          </table>
        </div>
      )}

      <div className="card">
        <h3>Báo cáo xuất kho theo tháng</h3>
        <div className="filter-row">
          <input
            type="month"
            value={reportMonth}
            onChange={(e) => {
              const nextMonth = e.target.value;
              setReportMonth(nextMonth);
              if (nextMonth) {
                loadReport(nextMonth);
              }
            }}
          />
          <button type="button" onClick={() => loadReport(reportMonth)}>Xem báo cáo</button>
        </div>
        {report && (
          <table>
            <thead><tr><th>Loại vật tư</th><th>Số yêu cầu</th><th>Tổng số lượng</th><th>Tổng tiền</th></tr></thead>
            <tbody>
              {report.categories.map((row) => (
                <tr key={row.category}>
                  <td>{CATEGORY_LABELS[row.category] || row.category}</td>
                  <td>{row.issuedRequestCount}</td>
                  <td>{row.issuedQuantity}</td>
                  <td>{money(row.totalAmount)}</td>
                </tr>
              ))}
              <tr>
                <td><strong>Tổng tháng {report.month}</strong></td>
                <td><strong>{report.totalRequestCount}</strong></td>
                <td><strong>{report.totalQuantity}</strong></td>
                <td><strong>{money(report.totalAmount)}</strong></td>
              </tr>
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
