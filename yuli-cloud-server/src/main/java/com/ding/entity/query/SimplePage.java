package com.ding.entity.query;

import com.ding.enums.PageSize;

public class  SimplePage {
    /**
    * pageNo：当前页码。
    * countTotal：总记录数。
    * pageSize：每页显示的记录数。
    * pageTotal：总页数。
    * start：分页查询的起始位置。
    * end：分页查询的结束位置。
    * */
    private Integer pageNo;
    private Integer countTotal;
    private Integer pageSize;
    private Integer pageTotal;
    private Integer start;
    private Integer end;

    public SimplePage() {
    }

    public SimplePage(Integer pageNo, Integer countTotal, Integer pageSize) {
        if(null==pageNo){
            pageNo=0;
        }
        this.pageNo = pageNo;
        this.countTotal = countTotal;
        this.pageSize = pageSize;
        action();
    }

    public SimplePage(Integer start, Integer end) {
        this.start = start;
        this.end = end;
    }

    public void action() {
        if(this.pageSize<=0){
            this.pageSize= PageSize.SIZE20.getSize();
        }
        if (this.countTotal>0){
            this.pageTotal = this.countTotal % this.pageSize ==0? this.countTotal /this.pageSize
                    : this.countTotal /this.pageSize+1;
        }else {
            pageTotal=1;
        }
        if(pageNo >pageTotal){
            pageNo = pageTotal;
        }
        this.start = (pageNo -1 ) *pageSize;
        this.end = this.pageSize;
    }

    public Integer getPageNo() {
        return pageNo;
    }

    public void setPageNo(Integer pageNo) {
        this.pageNo = pageNo;
    }

    public Integer getCountTotal() {
        return countTotal;
    }

    public void setCountTotal(Integer countTotal) {
        this.countTotal = countTotal;
        this.action();
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getPageTotal() {
        return pageTotal;
    }

    public void setPageTotal(Integer pageTotal) {
        this.pageTotal = pageTotal;
    }

    public Integer getStart() {
        return start;
    }

    public void setStart(Integer start) {
        this.start = start;
    }

    public Integer getEnd() {
        return end;
    }

    public void setEnd(Integer end) {
        this.end = end;
    }
}
