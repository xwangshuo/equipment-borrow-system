<template>
    <view>
        <!--标题和返回-->
		<cu-custom :bgColor="NavBarColor" isBack :backRouterName="backRouteName">
			<block slot="backText">返回</block>
			<block slot="content">eq_apply</block>
		</cu-custom>
		 <!--表单区域-->
		<view>
			<form>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">申请单号：</text></view>
                  <input  placeholder="请输入申请单号" v-model="model.applyNo"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">申请人ID：</text></view>
                  <input  placeholder="请输入申请人ID" v-model="model.applicantId"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">申请人姓名：</text></view>
                  <input  placeholder="请输入申请人姓名" v-model="model.applicantName"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">设备ID：</text></view>
                  <input  placeholder="请输入设备ID" v-model="model.equipmentId"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">设备名称(冗余)：</text></view>
                  <input  placeholder="请输入设备名称(冗余)" v-model="model.equipmentName"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">借用数量：</text></view>
                  <input type="number" placeholder="请输入借用数量" v-model="model.num"/>
                </view>
              </view>
              <my-date label="借用开始时间：" v-model="model.startTime" placeholder="请输入借用开始时间"></my-date>
              <my-date label="借用结束时间：" v-model="model.endTime" placeholder="请输入借用结束时间"></my-date>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">用途说明：</text></view>
                  <input  placeholder="请输入用途说明" v-model="model.purpose"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期)：</text></view>
                  <input  placeholder="请输入状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期)" v-model="model.status"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">审批人：</text></view>
                  <input  placeholder="请输入审批人" v-model="model.approver"/>
                </view>
              </view>
              <my-date label="审批时间：" v-model="model.approveTime" placeholder="请输入审批时间"></my-date>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">审批意见：</text></view>
                  <input  placeholder="请输入审批意见" v-model="model.approveRemark"/>
                </view>
              </view>
              <view class="cu-form-group">
                <view class="flex align-center">
                  <view class="title"><text space="ensp">删除标记：</text></view>
                  <input type="number" placeholder="请输入删除标记" v-model="model.delFlag"/>
                </view>
              </view>
				<view class="padding">
					<button class="cu-btn block bg-blue margin-tb-sm lg" @click="onSubmit">
						<text v-if="loading" class="cuIcon-loading2 cuIconfont-spin"></text>提交
					</button>
				</view>
			</form>
		</view>
    </view>
</template>

<script>
    import myDate from '@/components/my-componets/my-date.vue'

    export default {
        name: "EqApplyForm",
        components:{ myDate },
        props:{
          formData:{
              type:Object,
              default:()=>{},
              required:false
          }
        },
        data(){
            return {
				CustomBar: this.CustomBar,
				NavBarColor: this.NavBarColor,
				loading:false,
                model: {},
                backRouteName:'index',
                url: {
                  queryById: "/eqapply/eqApply/queryById",
                  add: "/eqapply/eqApply/add",
                  edit: "/eqapply/eqApply/edit",
                },
            }
        },
        created(){
             this.initFormData();
        },
        methods:{
           initFormData(){
               if(this.formData){
                    let dataId = this.formData.dataId;
                    this.$http.get(this.url.queryById,{params:{id:dataId}}).then((res)=>{
                        if(res.data.success){
                            console.log("表单数据",res);
                            this.model = res.data.result;
                        }
                    })
                }
            },
            onSubmit() {
                let myForm = {...this.model};
                this.loading = true;
                let url = myForm.id?this.url.edit:this.url.add;
				this.$http.post(url,myForm).then(res=>{
				   console.log("res",res)
				   this.loading = false
				   this.$Router.push({name:this.backRouteName})
				}).catch(()=>{
					this.loading = false
				});
            }
        }
    }
</script>
